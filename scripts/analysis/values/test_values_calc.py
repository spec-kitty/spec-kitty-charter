"""Tests for the E4 reference calculator: each pins one semantic rule of the E4 design.

Needs PyYAML (`pip install pyyaml`, or prefix with `uv run --with pyyaml`). Manual-only: CI does not run these.
Run: python3 -m unittest discover -s scripts/analysis/values -p 'test_*.py'
"""
from __future__ import annotations

import copy
import unittest
from pathlib import Path

import yaml

from values_calc import Model, Refused, report

HERE = Path(__file__).parent
DATA = yaml.safe_load((HERE / "book_project.yaml").read_text(encoding="utf-8"))


def by_id(items: list, **keys) -> dict:
    """Select the one entry whose fields match, so a mutation never depends on the order of the YAML."""
    (found,) = [i for i in items if all(i.get(k) == v for k, v in keys.items())]
    return found


def model(mutate=None) -> Model:
    data = copy.deepcopy(DATA)
    if mutate:
        mutate(data)
    return Model(data)


class Determinism(unittest.TestCase):
    def test_report_matches_the_committed_output(self):
        self.assertEqual(report(model()), (HERE / "book_project.out.md").read_text(encoding="utf-8"))


class UnknownIsNotNeutral(unittest.TestCase):
    def test_absent_statement_is_unknown_and_zero_is_neutral(self):
        m = model()
        row = m.c1_value_profile(["research-citation-discipline", "java-conventions"], {})["ammerse:agile"]
        self.assertEqual([a for a, *_ in row["neutral"]], ["research-citation-discipline"])
        self.assertEqual(row["unknown"], ["java-conventions"])

    def test_unknown_contributes_nothing_to_alignment_totals(self):
        m = model()
        prefs, _ = m.effective_preferences(None)
        totals = m.alignment_totals(["java-conventions"], {}, prefs)
        self.assertEqual(totals["book:behavioural-fidelity"]["total"], 0)
        self.assertEqual(totals["book:behavioural-fidelity"]["unknown"], 1)


class Conditions(unittest.TestCase):
    def test_conditional_impact_follows_the_stated_fact(self):
        m = model()
        sel = ["avoid-gold-plating"]
        short = m.c1_value_profile(sel, m.facts({"book::lifespan": "short-lived"}))["ammerse:maintainable"]
        long_ = m.c1_value_profile(sel, m.facts({"book::lifespan": "long-lived"}))["ammerse:maintainable"]
        unstated = m.c1_value_profile(sel, m.facts({}))["ammerse:maintainable"]
        self.assertEqual(short["deterring"], [])
        self.assertEqual([x[2] for x in long_["deterring"]], ["org:consultancy"])
        self.assertEqual([x[2] for x in unstated["undetermined"]], ["org:consultancy"])

    def test_value_scoping_facet_cannot_condition_applicability(self):
        def bad(d):
            by_id(d["offering"]["artefacts"], id="DIRECTIVE_010")["applicability"] = [{"facet": "book::lifespan", "any_of": ["long-lived"]}]
        with self.assertRaises(Refused):
            model(bad)


class Statements(unittest.TestCase):
    def test_impact_without_rationale_is_refused(self):
        def bad(d):
            by_id(d["offering"]["assessments"], artefact="DIRECTIVE_010", value="book:behavioural-fidelity")[
                "rationale"] = " "
        with self.assertRaises(Refused):
            model(bad)

    def test_impact_outside_the_ordinal_scale_is_refused(self):
        # 1.7, "2" and True would all pass int(): an impact is an ordinal integer, never coerced.
        for strength in (3, 1.7, "2", True):
            def bad(d, strength=strength):
                by_id(d["offering"]["assessments"], artefact="DIRECTIVE_010",
                      value="book:behavioural-fidelity")["strength"] = strength
            with self.assertRaises(Refused, msg=repr(strength)):
                model(bad)

    def test_profile_preference_is_validated_though_withheld(self):
        def bad(d):
            by_id(by_id(d["offering"]["profiles"], id="java-jenny")["creed"]["preferences"],
                  value="ammerse:maintainable")["preference"] = 5
        with self.assertRaises(Refused):
            model(bad)

    def test_a_clause_with_both_or_neither_operator_is_refused(self):
        for clause in ({"facet": "activity", "any_of": ["design"], "none_of": ["review"]}, {"facet": "activity"}):
            def bad(d, clause=clause):
                by_id(d["offering"]["artefacts"], id="avoid-gold-plating")["applicability"] = [clause]
            with self.assertRaises(Refused):
                model(bad)

    def test_preference_that_is_not_a_number_in_the_unit_interval_is_refused(self):
        # True and "0.5" would pass float(); a value stated twice in one layer is refused, not read as an override.
        for value in (1.2, True, "0.5"):
            def bad(d, value=value):
                by_id(d["establishment"]["project"]["creed"]["preferences"],
                      value="book:behavioural-fidelity")["preference"] = value
            with self.assertRaises(Refused, msg=repr(value)):
                model(bad)
        def twice(d):
            d["establishment"]["project"]["creed"]["preferences"].append(
                {"value": "ammerse:minimal", "preference": 0.1, "rationale": "again"})
        with self.assertRaises(Refused):
            model(twice)
        twice_in_request = [{"value": "ammerse:agile", "preference": 0.1, "rationale": "a"},
                            {"value": "ammerse:agile", "preference": 0.2, "rationale": "b"}]
        with self.assertRaises(Refused):
            model().effective_preferences(twice_in_request)

    def test_a_dangling_or_misspelt_reference_is_refused(self):
        # Each case would otherwise be dropped, never fail, or crash with a KeyError.
        def relation(**kw):
            return lambda d: d["offering"]["relations"].append({"stated_by": "x", "reason": "r", **kw})
        cases = {
            "unknown relation type": relation(relation="tensions", between=["DIRECTIVE_024", "DIRECTIVE_025"]),
            "between names one artefact": relation(relation="tension", between=["DIRECTIVE_024"]),
            "between endpoint unknown": relation(relation="supports", between=["DIRECTIVE_024", "nope"]),
            "reconciler unknown": relation(relation="reconciles_tension", **{"from": "nope"}, to=["DIRECTIVE_024"]),
            "undeclared facet in an impact condition": lambda d: by_id(
                d["offering"]["assessments"], artefact="avoid-gold-plating", value="ammerse:minimal").update(
                    when={"facet": "book::lifespn", "any_of": ["long-lived"]}),
            "undeclared facet in applicability": lambda d: by_id(
                d["offering"]["artefacts"], id="avoid-gold-plating").update(
                    applicability=[{"facet": "activty", "any_of": ["design"]}]),
            "adopted unknown": lambda d: d["establishment"]["project"]["adopted"].append("nope"),
            "locked unknown": lambda d: d["establishment"]["project"]["locked"].append("nope"),
            "realised_by unknown": lambda d: d["establishment"]["project"]["creed"]["tenets"][0][
                "realised_by"].append("nope"),
            "must_include unknown": lambda d: d["establishment_question"]["actor_constraints"][
                "must_include"].append("nope"),
            "candidate add unknown": lambda d: d["establishment_question"]["candidates"][0]["add"].append("nope"),
            "base unknown": lambda d: d["establishment_question"]["base"].append("nope"),
        }
        for name, bad in cases.items():
            with self.assertRaises(Refused, msg=name):
                model(bad)

    def test_assessors_are_kept_apart_never_averaged(self):
        def second_assessor(d):
            d["offering"]["assessments"].append(
                {"artefact": "avoid-gold-plating", "value": "ammerse:minimal", "strength": -1, "assessor": "other",
                 "rationale": "a second assessor disagrees"})
        m = model(second_assessor)
        facts = m.facts({"book::lifespan": "long-lived"})
        row = m.c1_value_profile(["avoid-gold-plating"], facts)["ammerse:minimal"]
        self.assertEqual(sorted((a, s) for _, s, a, _ in row["enabling"] + row["deterring"]),
                         [("open-packs:foundation (illustrative)", 2), ("other", -1)])
        prefs, _ = m.effective_preferences(None)
        total = m.alignment_totals(["avoid-gold-plating"], facts, prefs)["ammerse:minimal"]
        self.assertEqual((total["statements"], total["total"]), (2, 1))  # 2 + -1 summed, not one averaged value


class Preferences(unittest.TestCase):
    def test_most_specific_scope_wins_and_overridden_are_reported(self):
        m = model()
        prefs, overridden = m.effective_preferences(
            [{"value": "ammerse:minimal", "preference": -0.4, "rationale": "explain fully"}])
        self.assertEqual(prefs["ammerse:minimal"]["scope"], "request")
        self.assertIn(("ammerse:minimal", "request"), {(o["value"], o["overridden_by"]) for o in overridden})

    def test_profile_numbers_are_withheld_from_every_calculation(self):
        m = model()
        prefs, _ = m.effective_preferences(None)
        self.assertNotIn("profile", {p["scope"] for p in prefs.values()})
        diffs = m.c6_differences(None, "java-jenny")
        self.assertTrue(any("withheld" in d.get("status", "") for d in diffs))
        # java-jenny states maintainable +0.7: it must change neither the effective stance nor any total.
        self.assertEqual(prefs["ammerse:maintainable"]["preference"], 0.2)
        facts = m.facts(DATA["establishment_question"]["facts"])
        sel = DATA["establishment_question"]["base"]

        def without_profile(d):
            by_id(d["offering"]["profiles"], id="java-jenny")["creed"]["preferences"] = []
        m2 = model(without_profile)
        prefs2, _ = m2.effective_preferences(None)
        self.assertEqual(m.alignment_totals(sel, facts, prefs), m2.alignment_totals(sel, facts, prefs2))


class Obligations(unittest.TestCase):
    def test_bound_reads_force_not_adoption(self):
        m = model()
        notes = {o["artefact"]: o for o in m.c4_obligations(["DIRECTIVE_050", "plain-language"], {})}
        self.assertEqual(notes["DIRECTIVE_050"]["force"], "binding")
        self.assertEqual(notes["DIRECTIVE_050"]["allowances"], "none-declared")
        self.assertNotIn("no exception", notes["DIRECTIVE_050"]["note"])
        self.assertIn("not an obligation", notes["plain-language"]["note"])


class Findings(unittest.TestCase):
    def test_tension_is_reconciled_only_by_a_reconciler_in_the_selection(self):
        m = model()
        kinds = lambda sel: {f["finding"] for f in m.c3_findings(sel)}
        self.assertIn("unreconciled_tension", kinds(["DIRECTIVE_024", "DIRECTIVE_025"]))
        self.assertIn("tension-reconciled", kinds(["DIRECTIVE_024", "DIRECTIVE_025", "RECONCILE_CHANGE_SCOPE_TENSIONS"]))

    def test_an_organisation_stated_exclusion_still_only_warns(self):
        def org_level(d):
            for r in d["offering"]["relations"]:
                if r["relation"] == "excludes":
                    r["level"] = "organisation"
        m = model(org_level)
        (f,) = [f for f in m.c3_findings(["literal-translation", "idiomatic-redesign"]) if f["finding"] == "exclusion"]
        self.assertEqual(f["consequence (V-B)"], "finding (warns)")


class Selection(unittest.TestCase):
    def test_satisfying_set_and_dominance_give_no_order(self):
        m = model()
        q = DATA["establishment_question"]
        ok, failed = m.c7_satisfying(q)
        self.assertEqual([c["id"] for c in failed], ["both-translations"])
        prefs, _ = m.effective_preferences(None)
        result = m.c8_non_dominated(ok, m.facts(q["facts"]), prefs)
        self.assertEqual([r["id"] for r in result], sorted(r["id"] for r in result))
        self.assertTrue(all(r["non_dominated"] for r in result))

    def test_an_unknown_held_by_one_candidate_blocks_dominance(self):
        m = model()
        prefs, _ = m.effective_preferences(None)
        facts = m.facts({})
        a = {"id": "a", "selection": ["DIRECTIVE_036"]}   # maintainable +1, fidelity +2
        b = {"id": "b", "selection": ["DIRECTIVE_010"]}   # maintainable unknown, fidelity +2
        result = {r["id"]: r for r in m.c8_non_dominated([a, b], facts, prefs)}
        self.assertTrue(result["b"]["non_dominated"])
        self.assertEqual(result["b"]["incomparable_with"], ["a"])

    def test_shared_unknowns_cancel_and_dominance_is_found(self):
        m = model()
        prefs, _ = m.effective_preferences(None)
        facts = m.facts({})
        a = {"id": "a", "selection": ["DIRECTIVE_036", "java-conventions"]}
        b = {"id": "b", "selection": ["DIRECTIVE_036"]}
        prefs = {v: p for v, p in prefs.items() if v == "ammerse:maintainable"}
        result = {r["id"]: r for r in m.c8_non_dominated([a, b], facts, prefs)}
        self.assertEqual(result["b"]["dominated_by"], ["a"])

    def test_applicability_limits_what_a_question_counts(self):
        m = model()
        self.assertNotIn("DIRECTIVE_047", m.pertaining(["DIRECTIVE_047", "DIRECTIVE_036"], {"activity": "implementation"}))

    def test_ranking_needs_the_actors_weights_and_shows_ties(self):
        m = model()
        q = DATA["establishment_question"]
        ok, _ = m.c7_satisfying(q)
        prefs, _ = m.effective_preferences(None)
        with self.assertRaises(Refused):
            m.c9_ranking(ok, m.facts(q["facts"]), prefs, None)
        ranked = m.c9_ranking(ok, m.facts(q["facts"]), prefs, q["ranking_request"]["weights"])
        self.assertEqual([g["candidates"] for g in ranked if g["tie"]], [["idiomatic", "idiomatic-lean"]])
        w = q["ranking_request"]["weights"]
        for bad in ({"ammerse:agile": 1}, {"nonexistent:value": 5},
                    {**w, "book:behavioural-fidelity": -3}, {**w, "book:behavioural-fidelity": 0},
                    {**w, "book:behavioural-fidelity": True}, {**w, "book:behavioural-fidelity": "3"}):
            with self.assertRaises(Refused):
                m.c9_ranking(ok, m.facts(q["facts"]), prefs, bad)


if __name__ == "__main__":
    unittest.main()
