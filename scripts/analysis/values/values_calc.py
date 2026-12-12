#!/usr/bin/env python3
"""Reference calculator for the E4 values and creeds design (candidate, not the service).

It computes the decision-support calculations C1 to C9 of
docs/plans/engineering-notes/e4-values-and-creeds-2026-12-12.md (section 5) over a worked-example dataset, to show
that they are deterministic, useful and free of judgement. It is a prototype for discussion: the service would
implement the same semantics against its own model.

The four-part test it obeys:
  1. declared inputs only, with a published formula;
  2. every output shows its inputs and lists its unknowns;
  3. no unknown is filled, no relationship or impact is derived, no tie is broken, no threshold is invented;
  4. nothing is activated, refused or ordered by default (C9 orders only on an explicit request with weights).

Usage: python3 scripts/analysis/values/values_calc.py [dataset.yaml]
Standard library and PyYAML only. PyYAML is not in the standard library: install it (`pip install pyyaml`) or run
under `uv run --with pyyaml python3 ...`. This is a manual-only analysis tool: nothing in CI runs it or its tests.
"""
from __future__ import annotations

import sys
from dataclasses import dataclass
from pathlib import Path

import yaml

FORCE = {"required": "binding", "lenient-adherence": "binding-with-allowances", "advisory": "advisory"}
PROVENANCE = {"operator", "model-suggested-operator-confirmed", "default"}
RELATIONS = {"tension", "supports", "excludes", "reconciles_tension"}


def _is_number(x) -> bool:
    return isinstance(x, (int, float)) and not isinstance(x, bool)


class Refused(ValueError):
    """A dataset statement that the design refuses (E4 FR-V-01 to FR-V-10)."""


@dataclass(frozen=True)
class Statement:
    artefact: str
    value: str
    strength: int
    assessor: str
    rationale: str
    when: tuple  # ((facet, op, frozenset(values)),) or ()


# --------------------------------------------------------------------------------------------------- loading


def _clauses(raw) -> tuple:
    if not raw:
        return ()
    items = raw if isinstance(raw, list) else [raw]
    out = []
    for c in items:
        ops = [op for op in ("any_of", "none_of") if op in c]
        if "facet" not in c or len(ops) != 1:
            raise Refused(f"a condition clause names one facet and exactly one of any_of or none_of: {c!r}")
        out.append((c["facet"], ops[0], frozenset(c[ops[0]])))
    return tuple(out)


class Model:
    def __init__(self, data: dict):
        self.data = data
        off = data["offering"]
        self.values = {f"{vs['id']}:{v['id']}": v for vs in off["value_sets"] for v in vs["values"]}
        self.facets = {f["id"]: f for f in off.get("facets", [])}
        self.artefacts = {a["id"]: a for a in off["artefacts"]}
        self.relations = off.get("relations", [])
        est = data["establishment"]
        self.org = est.get("organisation", {})
        self.project = est["project"]
        self.profiles = {p["id"]: p for p in off.get("profiles", [])}
        self.statements = [self._statement(s) for s in off.get("assessments", []) + self.org.get("assessments", [])]
        self._validate()

    def _statement(self, s: dict) -> Statement:
        return Statement(s["artefact"], s["value"], s["strength"], s["assessor"], s.get("rationale", ""),
                         _clauses(s.get("when")))

    def _validate(self) -> None:
        for st in self.statements:
            if st.value not in self.values:
                raise Refused(f"impact on unknown value {st.value!r} ({st.artefact})")
            if type(st.strength) is not int or st.strength not in (-2, -1, 0, 1, 2):
                raise Refused(f"impact strength {st.strength} outside -2..+2 ({st.artefact}, {st.value})")
            if not st.rationale.strip():
                raise Refused(f"impact without rationale ({st.artefact}, {st.value})")
            if st.artefact not in self.artefacts:
                raise Refused(f"impact on unknown artefact {st.artefact!r}")
            for facet, _, _ in st.when:
                self._check_facet(facet, f"impact condition ({st.artefact}, {st.value})")
        for a in self.artefacts.values():
            for facet, _, _ in _clauses(a.get("applicability")):
                self._check_facet(facet, f"applicability of {a['id']}")
                if self.facets[facet].get("use") == "value-scoping":
                    raise Refused(f"applicability of {a['id']} uses value-scoping facet {facet} (E1 FR-5, E4 FR-V-10)")
        self._validate_relations()
        self._validate_references()
        for holder, prefs in self._standing_preferences():
            self.check_layer(prefs, holder)

    def _check_facet(self, facet: str, where: str) -> None:
        if facet not in self.facets:
            raise Refused(f"{where} names an undeclared facet {facet!r}")

    def _check_ids(self, ids, where: str) -> None:
        if not isinstance(ids, list):
            raise Refused(f"{where} must be a list of artefact ids: {ids!r}")
        for i in ids:
            if i not in self.artefacts:
                raise Refused(f"{where} names unknown artefact {i!r}")

    def _validate_relations(self) -> None:
        for r in self.relations:
            kind = r.get("relation")
            if kind not in RELATIONS:
                raise Refused(f"unknown relation type {kind!r}")
            if kind == "reconciles_tension":
                self._check_ids([r.get("from")], "reconciles_tension from")
                self._check_ids(r.get("to"), "reconciles_tension to")
            else:
                between = r.get("between")
                if not isinstance(between, list) or len(between) != 2:
                    raise Refused(f"{kind} 'between' names exactly two artefacts: {between!r}")
                self._check_ids(between, f"{kind} between")

    def _validate_references(self) -> None:
        self._check_ids(self.project.get("adopted", []), "project adopted")
        self._check_ids(self.project.get("locked", []), "project locked")
        for holder, creed in (("organisation", self.org.get("creed", {})), ("project", self.project.get("creed", {}))):
            for t in creed.get("tenets", []):
                self._check_ids(t.get("realised_by", []), f"{holder} tenet realised_by")
        q = self.data.get("establishment_question")
        if q:
            self._check_ids(q.get("base", []), "question base")
            self._check_ids(q.get("actor_constraints", {}).get("must_include", []), "question must_include")
            for c in q["candidates"]:
                self._check_ids(c["add"], f"candidate {c['id']} add")

    def check_layer(self, prefs: list, holder: str) -> None:
        """Validate every preference of one layer and refuse a value stated twice in it."""
        seen = set()
        for p in prefs:
            self.check_preference(p, holder)
            if p["value"] in seen:
                raise Refused(f"{holder}: preference on {p['value']} stated twice in one layer")
            seen.add(p["value"])

    def check_preference(self, p: dict, holder: str) -> None:
        if p["value"] not in self.values:
            raise Refused(f"{holder}: preference on unknown value {p['value']!r}")
        if not _is_number(p["preference"]) or not -1.0 <= p["preference"] <= 1.0:
            raise Refused(f"{holder}: preference {p['preference']} outside [-1, 1]")
        if not str(p.get("rationale", "")).strip():
            raise Refused(f"{holder}: preference on {p['value']} without rationale")
        if p.get("provenance", "operator") not in PROVENANCE:
            raise Refused(f"{holder}: unknown provenance {p.get('provenance')!r}")

    def _standing_preferences(self):
        yield self.org.get("holder", "organisation"), self.org.get("creed", {}).get("preferences", [])
        yield self.project["holder"], self.project.get("creed", {}).get("preferences", [])
        for pid, prof in sorted(self.profiles.items()):  # validated though withheld from calculations (DR-2)
            yield f"profile {pid}", prof.get("creed", {}).get("preferences", [])

    # ----------------------------------------------------------------------------------------- semantics

    @staticmethod
    def evaluate(clauses: tuple, facts: dict) -> str:
        """E1's three outcomes over stated facts: pertains, does-not-pertain, undetermined."""
        undetermined = False
        for facet, op, values in clauses:
            if facet not in facts:
                undetermined = True
                continue
            stated = set(facts[facet] if isinstance(facts[facet], list) else [facts[facet]])
            hit = bool(stated & values)
            if (op == "any_of" and not hit) or (op == "none_of" and hit):
                return "does-not-pertain"
        return "undetermined" if undetermined else "pertains"

    def force(self, artefact_id: str) -> str:
        return FORCE.get(self.artefacts[artefact_id].get("enforcement"), "none (guidance)")

    def facts(self, request_facts: dict | None) -> dict:
        merged = dict(self.project.get("facts", {}))
        merged.update(request_facts or {})
        return merged

    def effective_preferences(self, request_prefs: list | None) -> tuple[dict, list]:
        """V-D (ruled): most specific scope wins (request > project > organisation), for display and the alignment
        calculations C2, C8 and C9 only; every overridden statement is returned with its holder. Never touches force."""
        layers = [
            ("organisation", self.org.get("holder", "organisation"), self.org.get("creed", {}).get("preferences", [])),
            ("project", self.project["holder"], self.project.get("creed", {}).get("preferences", [])),
            ("request", "requester", request_prefs or []),
        ]
        effective, overridden = {}, []
        for scope, holder, prefs in layers:
            self.check_layer(prefs, holder)
            for p in prefs:
                if p["value"] in effective:
                    overridden.append({**effective[p["value"]], "overridden_by": scope})
                effective[p["value"]] = {"value": p["value"], "preference": float(p["preference"]), "scope": scope,
                                         "holder": holder, "rationale": p["rationale"],
                                         "provenance": p.get("provenance", "operator")}
        return effective, overridden

    # ----------------------------------------------------------------------------------------- calculations

    def c1_value_profile(self, selection: list, facts: dict) -> dict:
        """Per value: enabling, deterring, neutral, unknown and undetermined artefacts. No sum."""
        profile = {}
        for v in sorted(self.values):
            row = {"enabling": [], "deterring": [], "neutral": [], "undetermined": [], "unknown": []}
            for a in sorted(selection):
                stmts = [s for s in self.statements if s.artefact == a and s.value == v]
                applicable = [(s, self.evaluate(s.when, facts)) for s in stmts]
                live = [(s, o) for s, o in applicable if o != "does-not-pertain"]
                if not live:
                    row["unknown"].append(a)
                for s, outcome in live:
                    item = (a, s.strength, s.assessor, s.rationale)
                    if outcome == "undetermined":
                        row["undetermined"].append(item)
                    elif s.strength > 0:
                        row["enabling"].append(item)
                    elif s.strength < 0:
                        row["deterring"].append(item)
                    else:
                        row["neutral"].append(item)
            profile[v] = row
        return profile

    @staticmethod
    def c2_alignment(profile: dict, prefs: dict) -> list:
        """Sign alignment against effective preferences; signs only, no magnitude product."""
        out = []
        for v, p in sorted(prefs.items()):
            if p["preference"] == 0:
                continue
            for bucket in ("enabling", "deterring"):
                for a, strength, assessor, rationale in profile[v][bucket]:
                    aligned = (strength > 0) == (p["preference"] > 0)
                    out.append({"value": v, "artefact": a, "aligned": aligned, "strength": strength,
                                "assessor": assessor, "impact_rationale": rationale,
                                "preference": p["preference"], "preference_scope": p["scope"],
                                "preference_rationale": p["rationale"]})
        return out

    def c3_findings(self, selection: list) -> list:
        sel = set(selection)
        out = []
        reconcilers = [r for r in self.relations if r["relation"] == "reconciles_tension" and r["from"] in sel]
        for r in self.relations:
            if r["relation"] == "reconciles_tension":
                continue
            a, b = r["between"]
            both, one = a in sel and b in sel, (a in sel) != (b in sel)
            if r["relation"] == "tension" and both:
                by = sorted(x["from"] for x in reconcilers if set(r["between"]) <= set(x["to"]))
                out.append({"finding": "tension-reconciled" if by else "unreconciled_tension", "pair": [a, b],
                            "reconciled_by": by, "reason": r["reason"], "stated_by": r["stated_by"]})
            elif r["relation"] == "supports" and one:
                out.append({"finding": "support-gap", "pair": [a, b], "present": a if a in sel else b,
                            "reason": r["reason"], "stated_by": r["stated_by"]})
            elif r["relation"] == "excludes" and both:
                # V-B (ruled): a stated exclusion is an attributed statement and warns, whoever states it. Only a
                # legitimately established binding constraint may refuse a composition; none is modelled here.
                consequence = "finding (warns)"
                out.append({"finding": "exclusion", "pair": [a, b], "when": r.get("when"), "reason": r["reason"],
                            "stated_by": r["stated_by"], "consequence (V-B)": consequence})
        return out

    def c4_obligations(self, selection: list, prefs: dict) -> list:
        out = []
        locked = set(self.project.get("locked", []))
        for a in sorted(selection):
            f = self.force(a)
            touched = sorted(v for v, p in prefs.items()
                             if any(s.artefact == a and s.value == v for s in self.statements))
            if f in ("binding", "binding-with-allowances"):
                out.append({"artefact": a, "force": f,
                            "allowances": self.artefacts[a].get("allowances", "unspecified"),
                            "note": "bound: a preference does not apply" + (
                                " beyond the stated allowances" if f == "binding-with-allowances" else ""),
                            "preferences_touching": touched,
                            "exception": "a governance act, not a preference (D10); never 'no exception possible'"})
            elif a in locked:
                out.append({"artefact": a, "force": f, "note": f"locked (adoption) but {f} (force): "
                            "not an obligation; preferences may act", "preferences_touching": touched})
        return out

    def c5_tenet_coverage(self, selection: list) -> list:
        sel = set(selection)
        out = []
        for holder, creed in (("organisation", self.org.get("creed", {})), ("project", self.project.get("creed", {}))):
            for t in creed.get("tenets", []):
                realised = sorted(set(t.get("realised_by", [])) & sel)
                if not realised:
                    out.append({"holder": holder, "tenet": t["statement"], "basis": t["basis"]})
        return out

    def c6_differences(self, request_prefs: list | None, profile_id: str | None) -> list:
        layers = {"organisation": self.org.get("creed", {}).get("preferences", []),
                  "project": self.project.get("creed", {}).get("preferences", []),
                  "request": request_prefs or []}
        out = []
        values = sorted({p["value"] for ps in layers.values() for p in ps})
        for v in values:
            stated = {k: float(p["preference"]) for k, ps in layers.items() for p in ps if p["value"] == v}
            signs = {(x > 0) - (x < 0) for x in stated.values()}
            if len(stated) > 1 and len(signs) > 1:
                out.append({"value": v, "stated": stated})
        if profile_id and profile_id in self.profiles:
            creed = self.profiles[profile_id].get("creed", {})
            for p in creed.get("preferences", []):
                out.append({"value": p["value"], "profile": profile_id, "stated": p["preference"],
                            "status": "withheld from all calculations until I8 says go (DR-2)"})
        return out

    def c7_satisfying(self, question: dict) -> tuple[list, list]:
        cons = question.get("actor_constraints", {})
        ok, failed = [], []
        for c in question["candidates"]:
            sel = sorted(set(question["base"]) | set(c["add"]))
            reasons = [f"missing required {m}" for m in cons.get("must_include", []) if m not in sel]
            if cons.get("no_exclusion_findings"):
                reasons += [f"exclusion {f['pair']}" for f in self.c3_findings(sel) if f["finding"] == "exclusion"]
            (failed if reasons else ok).append({"id": c["id"], "selection": sel, "reasons": reasons})
        return ok, failed

    def alignment_totals(self, selection: list, facts: dict, prefs: dict) -> dict:
        """Per preferred value: sum of pertaining impact strengths times the sign of the preference.

        Published formula; statements of different assessors are each counted, never averaged; unknown and
        undetermined statements contribute nothing and are counted separately.
        """
        profile = self.c1_value_profile(self.pertaining(selection, facts), facts)
        totals = {}
        for v, p in sorted(prefs.items()):
            if p["preference"] == 0:
                continue
            sign = 1 if p["preference"] > 0 else -1
            known = profile[v]["enabling"] + profile[v]["deterring"] + profile[v]["neutral"]
            totals[v] = {"total": sign * sum(item[1] for item in known),
                         "statements": len(known),
                         "unknown": len(profile[v]["unknown"]), "undetermined": len(profile[v]["undetermined"]),
                         "unknown_artefacts": sorted(profile[v]["unknown"]),
                         "undetermined_artefacts": sorted({item[0] for item in profile[v]["undetermined"]})}
        return totals

    def pertaining(self, selection: list, facts: dict) -> list:
        """The artefacts of a selection whose own applicability does not fail on the stated facts."""
        return sorted(a for a in selection
                      if self.evaluate(_clauses(self.artefacts[a].get("applicability")), facts) != "does-not-pertain")

    def c8_non_dominated(self, candidates: list, facts: dict, prefs: dict) -> list:
        vec = {c["id"]: self.alignment_totals(c["selection"], facts, prefs) for c in candidates}

        sel = {c["id"]: set(self.pertaining(c["selection"], facts)) for c in candidates}

        def comparable(x, y, v):
            # Unknown is not neutral: an unknown or undetermined artefact that only one candidate holds makes the two
            # incomparable on v. Shared ones cancel, because they contribute the same nothing to both.
            only = sel[x] ^ sel[y]
            gaps = set(vec[x][v]["unknown_artefacts"]) | set(vec[y][v]["unknown_artefacts"]) \
                | set(vec[x][v]["undetermined_artefacts"]) | set(vec[y][v]["undetermined_artefacts"])
            return not (gaps & only)

        def dominates(x, y):
            values = list(vec[x])
            if not all(comparable(x, y, v) for v in values):
                return False
            xs = [vec[x][v]["total"] for v in values]
            ys = [vec[y][v]["total"] for v in values]
            return all(a >= b for a, b in zip(xs, ys)) and any(a > b for a, b in zip(xs, ys))

        out = []
        for c in sorted(vec):
            beaten_by = sorted(o for o in vec if o != c and dominates(o, c))
            incomparable = sorted(o for o in vec if o != c and not all(comparable(o, c, v) for v in vec[c]))
            out.append({"id": c, "non_dominated": not beaten_by, "dominated_by": beaten_by,
                        "incomparable_with": incomparable, "totals": vec[c]})
        return out

    def c9_ranking(self, candidates: list, facts: dict, prefs: dict, weights: dict | None) -> list:
        if not weights:
            raise Refused("a ranking needs the actor's own weights (FR-V-12)")
        for v in weights:
            if v not in self.values:
                raise Refused(f"a ranking weight names an unknown value {v!r}")
            if v not in prefs or prefs[v]["preference"] == 0:
                raise Refused(f"a ranking weight names {v!r}, on which no preference is stated")
            if not _is_number(weights[v]) or not weights[v] > 0:
                raise Refused(f"a ranking weight for {v!r} must be a positive number: {weights[v]!r}")
        scored = {}
        for c in candidates:
            t = self.alignment_totals(c["selection"], facts, prefs)
            # Published formula: score = sum over weighted values of weight x alignment total (C8's total).
            scored[c["id"]] = round(sum(float(w) * t[v]["total"] for v, w in weights.items()), 9)
        groups = {}
        for cid, s in scored.items():
            groups.setdefault(s, []).append(cid)
        return [{"score": s, "candidates": sorted(ids), "tie": len(ids) > 1}
                for s, ids in sorted(groups.items(), key=lambda kv: -kv[0])]

    # ----------------------------------------------------------------------------------------- consultation

    def applicable(self, facts: dict) -> tuple[list, list]:
        pertains, undetermined = [], []
        for a in sorted(self.project["adopted"]):
            outcome = self.evaluate(_clauses(self.artefacts[a].get("applicability")), facts)
            if outcome == "pertains":
                pertains.append(a)
            elif outcome == "undetermined":
                undetermined.append(a)
        return pertains, undetermined


# ------------------------------------------------------------------------------------------------- report


def _fmt_items(items) -> str:
    return "; ".join(f"`{a}` {s:+d} ({who}: {why})" for a, s, who, why in items) or "—"


def _fmt_finding(f: dict) -> str:
    pair = " and ".join(f"`{x}`" for x in f["pair"])
    if f["finding"] == "support-gap":
        return f"- support gap: {pair}; only `{f['present']}` is here ({f['stated_by']}: {f['reason']})"
    if f["finding"] == "exclusion":
        return (f"- exclusion: {pair} {f.get('when') or ''}; consequence {f['consequence (V-B)']} "
                f"({f['stated_by']}: {f['reason']})")
    by = ", ".join(f"`{x}`" for x in f["reconciled_by"]) or "nothing in force"
    return f"- {f['finding']}: {pair}, reconciled by {by} ({f['stated_by']}: {f['reason']})"


def _fmt_difference(d: dict) -> str:
    if "profile" in d:
        return f"- `{d['value']}`: profile `{d['profile']}` states {d['stated']:+}; {d['status']}"
    return f"- `{d['value']}`: " + ", ".join(f"{k} {v:+}" for k, v in d["stated"].items()) + " (stances differ)"


def report(model: Model) -> str:
    out = ["# E4 worked example: calculator output", "",
           "Generated by `scripts/analysis/values/values_calc.py` from `book_project.yaml`. Deterministic: the same",
           "input gives the same output. No order is given except C9, which the actor asked for.", ""]
    for r in model.data["consultations"]:
        facts = model.facts(r["facts"])
        prefs, overridden = model.effective_preferences(r.get("request_preferences"))
        applicable, undetermined = model.applicable(facts)
        out += [f"## Consultation {r['id']}", "", f"Actor: {r['actor']}. Facts: `{r['facts']}`.", "",
                f"- Applicable ({len(applicable)}): " + ", ".join(f"`{a}`" for a in applicable),
                f"- Undetermined: {', '.join(f'`{a}`' for a in undetermined) or '—'}"]
        if overridden:
            out.append("- Overridden preferences, most specific scope wins (V-D): " + "; ".join(
                f"{o['value']} {o['preference']:+} ({o['scope']}) by {o['overridden_by']}" for o in overridden))
        profile = model.c1_value_profile(applicable, facts)
        out += ["", "**C1 value profile** (preferred values only):", ""]
        for v in sorted(prefs):
            row = profile[v]
            out.append(f"- `{v}` (pref {prefs[v]['preference']:+}, {prefs[v]['scope']}): enabling "
                       f"{_fmt_items(row['enabling'])}; deterring {_fmt_items(row['deterring'])}; "
                       f"neutral {_fmt_items(row['neutral'])}; undetermined {_fmt_items(row['undetermined'])}; "
                       f"unknown {len(row['unknown'])}")
        mis = [m for m in model.c2_alignment(profile, prefs) if not m["aligned"]]
        out += ["", "**C2 misalignments:**", ""] + ([
            f"- `{m['artefact']}` {m['strength']:+d} on `{m['value']}` against {m['preference_scope']} "
            f"{m['preference']:+} — impact: {m['impact_rationale']}; preference: {m['preference_rationale']}"
            for m in mis] or ["- none"])
        out += ["", "**C3 findings:**", ""] + ([_fmt_finding(f) for f in model.c3_findings(applicable)] or ["- none"])
        out += ["", "**C4 obligations:**", ""] + ([
            f"- `{o['artefact']}`: {o['force']}" + (f", allowances {o['allowances']}" if 'allowances' in o else "")
            + f" — {o['note']}" for o in model.c4_obligations(applicable, prefs)] or ["- none"])
        diffs = model.c6_differences(r.get("request_preferences"), r["actor"])
        out += ["", "**C6 differences between holders:**", ""] + ([_fmt_difference(d) for d in diffs] or ["- none"])
        out.append("")

    q = model.data["establishment_question"]
    facts = model.facts(q["facts"])
    prefs, _ = model.effective_preferences(None)
    ok, failed = model.c7_satisfying(q)
    out += ["## Establishment question: which approach for the code chapters?", "",
            f"Facts: `{q['facts']}`. Actor constraints: `{q.get('actor_constraints')}`.", "",
            "**C7 satisfying candidates** (unordered): " + ", ".join(f"`{c['id']}`" for c in ok),
            "", "Not satisfying:", ""] + [f"- `{c['id']}`: {'; '.join(c['reasons'])}" for c in failed]
    out += ["", "**C8 dominance** over the preferred values, counting only the artefacts that pertain to the question's "
            "facts. Alignment total per value = sum over pertaining statements of sign(preference) x strength, each "
            "statement counted once with its assessor. Two candidates are incomparable on a value when an unknown or "
            "undetermined artefact is held by only one of them. Listed alphabetically, not ranked:", ""]
    for d in model.c8_non_dominated(ok, facts, prefs):
        totals = ", ".join(f"{v} {t['total']:+d} (unknown {t['unknown']})" for v, t in d["totals"].items())
        status = "non-dominated" if d["non_dominated"] else f"dominated by {', '.join(d['dominated_by'])}"
        inc = f"; incomparable with {', '.join(d['incomparable_with'])}" if d["incomparable_with"] else ""
        out.append(f"- `{d['id']}`: {status}{inc}. {totals}")
    tenets = model.c5_tenet_coverage(sorted(set(q["base"])))
    out += ["", "**C5 tenets with no realising artefact in the base selection:**", ""] + (
        [f"- {t['holder']} ({t['basis']}): {t['tenet']}" for t in tenets] or ["- none"])
    rank = q.get("ranking_request")
    if rank:
        out += ["", "**C9 ranking** — a recommendation parameterised by the actor's own weights "
                f"`{rank['weights']}`; score = sum of weight x C8 alignment total; research-grade (ADR-0014 D-3), "
                "ties shown; unknown and undetermined artefacts add nothing to a score, and C8 lists them:", ""]
        for g in model.c9_ranking(ok, facts, prefs, rank.get("weights")):
            out.append(f"- {g['score']:+.1f}: {', '.join(g['candidates'])}" + (" (tie)" if g["tie"] else ""))
    return "\n".join(out) + "\n"


def main(argv: list[str]) -> int:
    path = Path(argv[1]) if len(argv) > 1 else Path(__file__).with_name("book_project.yaml")
    model = Model(yaml.safe_load(path.read_text(encoding="utf-8")))
    sys.stdout.write(report(model))
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv))
