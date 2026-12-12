"""Exercise a generated charter client against a locally started charter service, with no Core involved.

Usage: python exercise.py <base-url> <token-file>
Prints one line per probe: name, outcome, detail. Exit 0 when every expected outcome held, the two documented
gaps of the generated Python client included (a 304 is raised; application/yaml is not decoded).
"""
import json
import sys

import charter_client
from charter_client.api.service_api import ServiceApi
from charter_client.api.offering_api import OfferingApi
from charter_client.api.activation_api import ActivationApi
from charter_client.exceptions import ApiException
from charter_client.models.problem import Problem

base, token = sys.argv[1], open(sys.argv[2]).read().strip()
results = []


def probe(name, fn, expect):
    try:
        value = fn()
        outcome = "ok"
        detail = value
    except ApiException as e:
        outcome = f"http {e.status}"
        try:
            p = Problem.from_json(e.body)
            detail = {"problem": {"status": p.status, "title": p.title, "code": getattr(p, "code", None)},
                      "ctype": e.headers.get("Content-Type")}
        except Exception as parse_error:  # noqa: BLE001 - report, do not hide
            detail = {"unparsed_body": (e.body or "")[:200], "parse_error": repr(parse_error)}
    except Exception as e:  # noqa: BLE001
        outcome = "client-error"
        detail = repr(e)[:300]
    held = outcome == expect
    results.append(held)
    print(f"{'PASS' if held else 'FAIL'} | {name} | {outcome} (expected {expect}) | {detail}")


def equal(value, wanted):
    """Returns value when it equals wanted; otherwise raises, so the probe fails."""
    if value != wanted:
        raise AssertionError(f"{value!r} != {wanted!r}")
    return value


def at_least(value, floor):
    """Returns value when it is above floor; otherwise raises, so a probe that only got an empty answer fails."""
    if not value > floor:
        raise AssertionError(f"{value!r} is not above {floor!r}")
    return value


def contains(values, wanted):
    """Returns values when they include every wanted item; otherwise raises."""
    missing = [w for w in wanted if w not in values]
    if missing:
        raise AssertionError(f"{values!r} lacks {missing!r}")
    return values


def client(tok):
    cfg = charter_client.Configuration(host=base + "/api/v1", access_token=tok)
    return charter_client.ApiClient(cfg)


with client(token) as c:
    svc, off, act = ServiceApi(c), OfferingApi(c), ActivationApi(c)
    def info():
        i = svc.get_service_info()
        if not (i.worktree and i.source_fingerprint.startswith("sha256:") and i.links["self"].href == "/api/v1/info"):
            raise AssertionError(f"service info is not shaped as the contract says: {i.to_dict()!r}")
        return i.to_dict()
    probe("getServiceInfo", info, "ok")
    probe("getApiRoot links", lambda: contains(sorted(svc.get_api_root().links.keys()),
                                               ["activations", "info", "kinds", "offering"]), "ok")
    def info_headers():
        raw = svc.get_service_info_with_http_info()
        headers = {k: v for k, v in raw.headers.items() if k.lower().startswith("charter-")}
        return contains(sorted(k.lower() for k in headers),
                        ["charter-contract-version", "charter-source-fingerprint", "charter-worktree"]) and headers
    probe("getServiceInfo charter-* headers", info_headers, "ok")
    probe("getOffering packs", lambda: contains([p.pack_id for p in off.get_offering().packs], ["built-in"]), "ok")
    probe("getKindTaxonomy kinds", lambda: at_least(len(off.get_kind_taxonomy().kinds), 0), "ok")
    from charter_client.models.activation_config import ActivationConfig
    from charter_client.models.pack_pin import PackPin
    probe("createActivation unknown pack -> 422",
          lambda: act.create_activation(ActivationConfig(schema_version=2, packs=[PackPin(pack_id="no-such-pack")])), "http 422")
    created = {}
    def mk():
        a = act.create_activation(ActivationConfig(schema_version=2, packs=[PackPin(pack_id="built-in")]))
        created["id"] = a.activation_id
        at_least(len(a.activation_id), 0)
        created["revision"] = a.revision
        return {"activationId": a.activation_id, "revision": a.revision}
    probe("createActivation built-in", mk, "ok")
    aid = created.get("id", "missing")
    probe("getActivation", lambda: equal(act.get_activation(aid).revision, created.get("revision")), "ok")
    def ctx():
        r = act.get_effective_action_context_with_http_info(aid, "software-dev", "specify")
        d = r.data.to_dict()
        arts = d.get("artifacts") or []
        at_least(len(arts), 0)
        return {"etag": r.headers.get("ETag"), "artifacts": len(arts),
                "sample": [f"{a.get('kind')}:{a.get('artifactId')}" for a in arts[:4]], "keys": sorted(d.keys())}
    probe("getEffectiveActionContext software-dev/specify", ctx, "ok")
    def ctx304():
        r = act.get_effective_action_context_with_http_info(aid, "software-dev", "specify")
        r2 = act.get_effective_action_context_with_http_info(aid, "software-dev", "specify", if_none_match=r.headers.get("ETag"))
        return r2.status_code
    # Known gap, documented in generate-a-client.md (#710): the generated client raises the 304 as an ApiException.
    probe("getEffectiveActionContext If-None-Match (known gap: 304 raised)", ctx304, "http 304")
    probe("getEffectiveActionContext unknown action -> 404",
          lambda: act.get_effective_action_context(aid, "software-dev", "no-such-action"), "http 404")
    probe("getEffectiveStepPrompt specify",
          lambda: at_least(len(act.get_effective_step_prompt(aid, "software-dev", "specify").to_dict().get("prompt") or ""), 0), "ok")
    probe("getActivation unknown", lambda: act.get_activation("does-not-exist").to_dict(), "http 404")
    # Known gap, documented in generate-a-client.md (#710): the Python client cannot decode application/yaml, the
    # answer of getOpenApiDocument and getActivationVocabularyContextive; it raises ApiException(status=0).
    probe("getOpenApiDocument (known gap: application/yaml)", lambda: len(svc.get_open_api_document()), "http 0")
    from charter_client.api.vocabulary_api import VocabularyApi
    probe("getActivationVocabularyContextive (known gap: application/yaml)",
          lambda: VocabularyApi(c).get_activation_vocabulary_contextive(aid), "http 0")

# Offline: what the guide's options and enum template exist for. A later 0.x minor may add an enum value or a member
# to a response; the client must decode both instead of failing (generate-a-client.md, "The options, and why").
from charter_client.models.activatable_kind import ActivatableKind
from charter_client.models.service_info import ServiceInfo
probe("an unknown enum value decodes to UNKNOWN_DEFAULT_OPEN_API (the enum template's _missing_)",
      lambda: equal(ActivatableKind("a-kind-from-a-later-minor").name, "UNKNOWN_DEFAULT_OPEN_API"), "ok")
probe("an unknown member is tolerated (disallowAdditionalPropertiesIfNotPresent=false)",
      lambda: equal(ServiceInfo.from_dict({"contractVersion": "0.2.0", "serviceVersion": "0.1.0", "worktree": "w",
                                           "sourceFingerprint": "sha256:" + "0" * 64,
                                           "_links": {"self": {"href": "/api/v1/info"}},
                                           "aMemberFromALaterMinor": 1}).contract_version, "0.2.0"), "ok")

with client("x" * 40) as c:
    probe("wrong token -> 401 problem", lambda: ServiceApi(c).get_service_info(), "http 401")

print(json.dumps({"passed": sum(results), "total": len(results)}))
sys.exit(0 if all(results) else 1)
