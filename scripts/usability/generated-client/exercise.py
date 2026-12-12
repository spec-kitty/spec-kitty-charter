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
    held = outcome == expect if expect else True
    results.append(held)
    print(f"{'PASS' if held else 'FAIL'} | {name} | {outcome} (expected {expect}) | {detail}")


def client(tok):
    cfg = charter_client.Configuration(host=base + "/api/v1", access_token=tok)
    return charter_client.ApiClient(cfg)


with client(token) as c:
    svc, off, act = ServiceApi(c), OfferingApi(c), ActivationApi(c)
    probe("getServiceInfo", lambda: svc.get_service_info().to_dict(), "ok")
    probe("getApiRoot links", lambda: sorted((svc.get_api_root().to_dict().get("_links") or {}).keys()), "ok")
    raw = svc.get_service_info_with_http_info()
    print("     headers:", {k: v for k, v in raw.headers.items() if k.lower().startswith("charter-")})
    probe("getOffering packs", lambda: [p.get("id") or p.get("packId") or p for p in
                                        (off.get_offering().to_dict().get("packs") or [])], "ok")
    probe("getKindTaxonomy kinds", lambda: len(off.get_kind_taxonomy().to_dict().get("kinds") or []), "ok")
    from charter_client.models.activation_config import ActivationConfig
    from charter_client.models.pack_pin import PackPin
    probe("createActivation unknown pack -> 422",
          lambda: act.create_activation(ActivationConfig(schema_version=2, packs=[PackPin(pack_id="no-such-pack")])), "http 422")
    created = {}
    def mk():
        a = act.create_activation(ActivationConfig(schema_version=2, packs=[PackPin(pack_id="built-in")]))
        created["id"] = a.activation_id
        return {"activationId": a.activation_id, "revision": a.revision}
    probe("createActivation built-in", mk, "ok")
    aid = created.get("id", "missing")
    probe("getActivation", lambda: act.get_activation(aid).revision, "ok")
    def ctx():
        r = act.get_effective_action_context_with_http_info(aid, "software-dev", "specify")
        d = r.data.to_dict()
        arts = d.get("artifacts") or []
        return {"etag": r.headers.get("ETag"), "artifacts": len(arts),
                "sample": [a.get("urn") or a.get("id") for a in arts[:4]], "keys": sorted(d.keys())}
    probe("getEffectiveActionContext software-dev/specify", ctx, "ok")
    def ctx304():
        r = act.get_effective_action_context_with_http_info(aid, "software-dev", "specify")
        r2 = act.get_effective_action_context_with_http_info(aid, "software-dev", "specify", if_none_match=r.headers.get("ETag"))
        return r2.status_code
    # Known gap (generate-a-client.md caveats): the generated client raises the 304 as an ApiException.
    probe("getEffectiveActionContext If-None-Match (known gap: 304 raised)", ctx304, "http 304")
    probe("getEffectiveActionContext unknown action -> 404",
          lambda: act.get_effective_action_context(aid, "software-dev", "no-such-action"), "http 404")
    probe("getEffectiveStepPrompt specify",
          lambda: len(act.get_effective_step_prompt(aid, "software-dev", "specify").to_dict().get("prompt") or ""), "ok")
    probe("getActivation unknown", lambda: act.get_activation("does-not-exist").to_dict(), "http 404")
    # Known gap: the Python client cannot decode application/yaml; it raises ApiException(status=0).
    probe("getOpenApiDocument (known gap: application/yaml)", lambda: len(svc.get_open_api_document()), "http 0")

with client("x" * 40) as c:
    probe("wrong token -> 401 problem", lambda: ServiceApi(c).get_service_info(), "http 401")

print(json.dumps({"passed": sum(results), "total": len(results)}))
sys.exit(0 if all(results) else 1)
