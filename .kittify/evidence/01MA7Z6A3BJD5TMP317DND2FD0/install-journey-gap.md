Install-journey check (Op 01MA7Z6A3BJD5TMP317DND2FD0, reviewer-renata). Analysis only; no files changed, no installer built.

Question: does Charter have a manual installation journey that is "documented and qualified" (Architect B4; Wayfinder ADR-0010 decision 1)?

Short answer (interpretation): Documented: mostly, for a developer. Qualified: the runtime is, but the documented consumer steps are not. As written, it does not meet B5's standard journey, because it never acquires the foundation pack.

OBSERVATIONS
1. The guide exists: docs/guides/run-the-service.md ("Run the service", doc_status: draft, updated 18 Dec).
   It covers: Java 25 or later (Temurin 25 qualified; linux-x64, linux-arm64, macOS arm64, Windows x64), getting the jar, CHARTER_TOKEN, the config root, java -jar, readiness on /api/v1/info, an offering, an activation, the effective read, registration at run time (off by default; filesystem, https and git sources), presets, a project pack, and troubleshooting.
2. Runtime qualification exists and runs per release. The service.yml jar-journey runs on 4 OSes: linux-x64, linux-arm64 and windows-x64 gate the release (check-jar-journeys.sh); macOS is reported only.
   It covers launch, readiness, smoke checks, a governed read, termination, port release, restart on the same root and root writability.
   It uses the build's jar and a test smoke pack. Evidence: run 50279641771 passed on all 4 OSes.
3. The documented consumer journey is not qualified anywhere.
   - scripts/usability/quickstart.sh (J11) walks the guide's steps, but no workflow runs it (grep of .github/workflows: no reference).
   - No check, in CI or scripted, covers download from the GitHub release, verification of SHA256SUMS or the attestation, or placing or registering real packs.
4. Acquisition and verification live in the contributor guide. The guide links service-build.md "Release a service version" for getting and checking the jar, so a consumer reads the release procedure to install.
5. The foundation pack is not in the journey. The examples use the charter's test-fixture packs (built-in, org-base); open-packs is mentioned only as "works the same way" and as a pack_id to build on. Nothing says where to get the foundation pack, which version, or how to verify it.
6. It conflicts with B5. open-packs packs/foundation/pack.yaml (at 89c5503) declares pack_level: built-in. The guide and ADR-0065 D3 say "registration writes org and project packs only", so the foundation pack can only be placed, not registered. B5 asks the standard journey to "acquire and register the foundation pack by default". This is the #773 review I do after the rc.6 tags.
7. Windows is a gating platform, but every command is bash and openssl (token generation, env vars, curl); there are no Windows steps.
8. The guide does not say how to run the service as a long-lived process (start on boot, logs, stop). Only the Ctrl-C path is implied. B4 doesn't need this; I note it for completeness.

AGAINST THE BAR
ADR-0010 is Proposed, and its open question 1 leaves "adequately qualified" undefined at ecosystem level (a documented prerequisite / a scripted start and check per OS / a consumer walk-through / all three). It says that until it is defined, "each component judges its own qualification".
- Documented prerequisite: met.
- Scripted start and check per OS: met (the jar journey, 3 OSes gating).
- Consumer walk-through: documented in draft, never executed in CI; acquisition, verification and the foundation pack are missing.

OPTIONS (proposal)
A. Accept as is: B4 is met by the runtime journey plus the draft guide. Cheapest, but the walk-through a 4.0.0 user follows (download, verify, foundation pack) is untested and the foundation pack is absent.
B. Close the documentation gaps only: a consumer "Install Charter" section or guide (download from the release, sha256sum plus gh attestation verify, Java check, PowerShell equivalents, acquire the foundation pack at a pinned open-packs version and place it), and move the guide out of draft. About a day; still unexecuted.
C. Option B, plus qualify it: run quickstart.sh, or a consumer-journey script, per release against the published assets on the 3 gating OSes. It would download the release, verify the checksum and attestation, use the real foundation pack, and run the activation and effective read. This is the jar journey's pattern, pointed at what a user does.
D. Option C, plus a decision on B5 first: how the foundation pack enters (placed as built-in, or registered by first-start provisioning under B6). That needs the ADR-0065 D3 review on #773 and possibly a superseding ADR, which comes back to you before any code.

RECOMMENDATION
Take C now, with the foundation pack placed, which works today under D3. Then take D through the #773 review: the B5 and B6 decision changes only the "how the foundation pack enters" step, not the rest of the qualified journey.
Two cheap questions for the Operator or Architect:
(1) Does "qualified" for B4 include execution of the consumer walk-through per release (my reading: yes, given ADR-0010's per-platform-evidence risk)?
(2) Should the consumer journey pin an open-packs release of the foundation pack, and does open-packs publish one? I could not check open-packs releases; this session has no GitHub API access to that repository.

Nothing is filed yet. With a go-ahead, I'll file C as a Charter issue (or a Mission, if you want a spec) and fold item 6 into the #773 comment.
