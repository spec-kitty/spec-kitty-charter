<!-- spec-kitty:orientation -->
**Spec Kitty v4.0.0rc8** — project: spec-kitty-charter (healthy)

Two usage patterns:
- **Full mission** (spec → plan → tasks → implement → review → merge):
  trigger: "spec out", "create a mission", "write a spec", "plan this"
  → run `/spec-kitty.specify`
- **Lightweight dispatch** (ad-hoc fix, question, or advice — no mission created):
  trigger: "hey spec kitty", "use spec kitty to", "spec kitty <anything>"
  → **ALWAYS run `spec-kitty dispatch "<request verbatim>"` — do NOT answer directly.**
  If you know the right profile, pass it to skip routing:
  `spec-kitty dispatch "<request verbatim>" --profile <profile-id>`
  Reason: `spec-kitty dispatch` loads governance context, routes the request,
  and opens the Op. Skipping it produces ungoverned, untracked responses.
  After finishing the work, close the Op with the command printed in the capsule
  (`spec-kitty profile-invocation complete --invocation-id <id> --outcome <done|failed|abandoned>`).
<!-- /spec-kitty:orientation -->

## Model rules for agents (operator, 2026-11-10)

Read `.kittify/charter/charter.md` before planning. Two rules from it that sessions have missed:

- **The charter's model is canonical.** When a shape changes, define the rationalized shape and
  replace the old one outright: no deprecation window, no legacy reader beside the new one, no
  "core first" ordering. `spec-kitty-open-packs` follows the model; core aligns later through the
  generated client.
- **Tests and examples use only the canonical shape**, except tests of error handling (an invalid
  pack or invalid content). Update fixtures, example packs and contract examples with the model;
  never exclude a field from a parity or round-trip check to make a test pass.

## Issue rules for agents (operator, 2026-11-11)

Read `docs/development/issue-tracker.md` before you file or close an issue. In short:

- Handle every review finding when the work lands (`charter.md`, "How work lands"): fix a HIGH
  before the merge; fix a MEDIUM and fold a LOW or NIT too. Defer a finding below HIGH only when
  the size of its fix warrants it: file a MEDIUM with the `follow-up` label, record a LOW or NIT
  under "Not done". Escalate a finding that needs an operator decision. Only the operator accepts a
  deviation. File an issue only for a deferred MEDIUM, a defect outside the Mission's domain
  (boy-scout rule), or when the operator asks.
- At every closeout and landing, close the issues the work delivered (`Closes #N`, or close them
  with evidence) and tick the parent epic.
- Pack content goes to `spec-kitty-open-packs`; core work is not filed here until incorporation.

## Orchestration rules for agents (operator, 2026-11-25)

- No reviewer sessions: the runner runs its own adversarial review with in-session subagents, sized
  to the change's risk, handles each finding by severity and posts an "Adversarial review
  (in-session subagents)" comment that describes the review actually performed and its material
  limitations (`charter.md`, "Orchestrating cloud sessions"; "How work lands": proportionate review
  and corroboration).
  Detail: `docs/development/cloud-session-setup.md`, "Running several cloud sessions".

## Commit rules for agents (operator, 2026-11-25)

- Every commit a Claude agent session makes in this repository ends with
  `Co-Authored-By: Claude <noreply@anthropic.com>`, with no model name. No commit message or PR
  body names a model.

## Purpose before proxy (operator, 2026-12-08)

The "Purpose before proxy" directive binds all work here and wins over conflicting text. Read it in
the open-packs foundation pack, `DIRECTIVE_056` (`charter.md`, "Purpose before proxy", says where).
Integrity protections, PROJECT_002, the required CI gate and release requirements stay in force.
No separate attestation, checklist, test suite or recurring report is required merely to
demonstrate adherence.
