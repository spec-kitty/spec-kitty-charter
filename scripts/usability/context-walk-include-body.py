#!/usr/bin/env python3
"""Count the HTTP calls and the wall time a client spends assembling one coherent context per action with include=body (J5).

The variant of ``context-walk-latency.py`` (E7's baseline walk, on ``origin/claude/e7-j5-composition-memo``, not on
this branch) for the inline bodies: each action context is read with ``include=body``, so an item that carries its
``body`` needs no read of its ``artifact`` link; only an item without one (a kind the templated pack read does not
answer) is still read by its link. No context item carries a ``references`` link today, so the walk reads no
references; it follows one only if an item carries it, as the baseline does. Everything else is the same walk, so the
two summaries compare call for call.

Run as ``python3 -I scripts/usability/context-walk-include-body.py`` (standard library only) against a running service:

    BASE_URL           the service, e.g. http://127.0.0.1:8080
    TOKEN_FILE         a file that holds the service token (read, never printed)
    MISSION_TYPE       the mission type to walk, e.g. software-dev
    --packs A,B        the activation's packs (default: none, so every configured pack)
    --preset PACK/ID   a preset to apply to the activation before the walk, e.g. built-in/default

It creates one activation, reads the mission type's steps, and per action reads the action context with its bodies,
then the text of each item that carries none (its ``artifact`` link), then the action prompt.
Every call is counted and nothing is cached on the client side, so the numbers are the service's. The last line is a
JSON summary; compare a before and an after with the same packs, the same mission type and the same preset.
"""

from __future__ import annotations

import argparse
import json
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path


class Client:
    """A counting HTTP client over the service's JSON API."""

    def __init__(self, base: str, token: str) -> None:
        self.base = base.rstrip("/")
        self.token = token
        self.calls = 0
        self.bytes = 0
        self.kinds: dict[str, list[float]] = {}

    def call(self, method: str, path: str, body: object = None, kind: str = "other",
             headers: dict[str, str] | None = None) -> tuple[int, object]:
        started = time.perf_counter()
        try:
            return self._call(method, path, body, headers or {})
        finally:
            tally = self.kinds.setdefault(kind, [0, 0.0])
            tally[0] += 1
            tally[1] += time.perf_counter() - started

    def _call(self, method: str, path: str, body: object, headers: dict[str, str]) -> tuple[int, object]:
        if path.startswith("http"):
            url = path
        elif path.startswith("/api/"):
            url = self.base + path
        else:
            url = self.base + "/api/v1" + path
        data = json.dumps(body).encode() if body is not None else None
        request = urllib.request.Request(url, data=data, method=method)
        request.add_header("Authorization", f"Bearer {self.token}")
        if data is not None:
            request.add_header("Content-Type", "application/json")
        for name, value in headers.items():
            request.add_header(name, value)
        self.calls += 1
        try:
            with urllib.request.urlopen(request, timeout=60) as response:
                raw = response.read()
                self.bytes += len(raw)
                is_json = response.headers.get_content_type().endswith("json")
                return response.status, (json.loads(raw) if raw and is_json else raw)
        except urllib.error.HTTPError as refused:
            raw = refused.read()
            is_json = refused.headers.get_content_type().endswith("json")
            return refused.code, (json.loads(raw) if raw and is_json else raw)


def href(links: dict | None, rel: str) -> str | None:
    value = (links or {}).get(rel)
    if isinstance(value, list):
        value = value[0] if value else None
    return value.get("href") if isinstance(value, dict) else None


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("base_url")
    parser.add_argument("token_file", type=Path)
    parser.add_argument("mission_type")
    parser.add_argument("--packs", default="")
    parser.add_argument("--preset", default="")
    args = parser.parse_args()

    client = Client(args.base_url, args.token_file.read_text(encoding="utf-8").strip())
    config: dict[str, object] = {"schemaVersion": 2, "selected": {"mission_type": [args.mission_type]}}
    if args.packs:
        config["packs"] = [{"packId": pack} for pack in args.packs.split(",")]
    status, activation = client.call("POST", "/activations", config, "setup")
    if status != 201:
        print("createActivation", status, json.dumps(activation)[:600])
        return 2
    activation_id = activation["activationId"]
    if args.preset:
        if args.preset.count("/") != 1:
            parser.error("--preset takes PACK/ID, e.g. built-in/default")
        _, preset_id = args.preset.split("/")  # the activation's preset route names the preset id alone
        status, applied = client.call("PUT", f"/activations/{activation_id}/presets/{preset_id}", {}, "setup",
                                      {"If-Match": f'"{activation["revision"]}"'})
        if status >= 300:
            print("applyActivationPreset", args.preset, status, json.dumps(applied)[:300])
            return 2
    status, mission_type = client.call("GET", f"/activations/{activation_id}/artifacts/mission_type/{args.mission_type}")
    if status != 200:
        print("mission type", status, json.dumps(mission_type)[:400])
        return 2
    steps = [step.get("id") for step in (mission_type.get("missionType") or {}).get("steps") or []]
    print(f"activation {activation_id}; {len(steps)} steps")

    rows = []
    walk_started, calls_before = time.perf_counter(), client.calls
    prefix = f"/activations/{activation_id}/mission-types/{args.mission_type}/actions"
    for action in steps:
        calls_at, started = client.calls, time.perf_counter()
        status, context = client.call("GET", f"{prefix}/{action}/context?include=body", None, "context")
        items = (context.get("artifacts") or []) if status == 200 else []
        for item in items:
            for rel in ("artifact", "references"):
                if rel == "artifact" and "body" in item:
                    continue
                link = href(item.get("_links"), rel)
                if link:
                    client.call("GET", link, None, rel)
        if status == 200:
            client.call("GET", f"{prefix}/{action}/prompt", None, "prompt")
        rows.append((action, status, len(items), client.calls - calls_at, time.perf_counter() - started))
    walk_calls, walk_seconds = client.calls - calls_before, time.perf_counter() - walk_started

    print(f"{'action':28} status items calls  seconds")
    for action, status, items, calls, seconds in rows:
        print(f"{action:28} {status:6} {items:5} {calls:5}  {seconds:7.3f}")
    print("per call kind:", {kind: {"calls": int(n), "avg_s": round(total / n, 3)}
                             for kind, (n, total) in client.kinds.items()})
    print(json.dumps({
        "mission_type": args.mission_type,
        "include": "body",
        "actions": len(rows),
        "walk_calls": walk_calls,
        "walk_seconds": round(walk_seconds, 3),
        "bytes": client.bytes,
        "max_calls_one_action": max((row[3] for row in rows), default=0),
        "max_seconds_one_action": round(max((row[4] for row in rows), default=0), 3),
    }))
    return 0 if all(row[1] == 200 for row in rows) else 1


if __name__ == "__main__":
    sys.exit(main())
