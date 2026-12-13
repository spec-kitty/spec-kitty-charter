package ai.speckitty.charter.activations.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.activations.domain.ActivationDocument;
import ai.speckitty.charter.activations.domain.ActivationId;
import ai.speckitty.charter.activations.domain.Applicability;
import ai.speckitty.charter.activations.domain.ClosureSnapshot;
import ai.speckitty.charter.activations.domain.ClosureSnapshots;
import ai.speckitty.charter.activations.domain.EffectiveTag;
import ai.speckitty.charter.activations.domain.EnvironmentLens;
import ai.speckitty.charter.activations.domain.FacetIndex;
import ai.speckitty.charter.activations.domain.PackRef;
import ai.speckitty.charter.activations.domain.StoredActivation;
import ai.speckitty.charter.activations.infra.storage.InMemoryActivationRepository;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RefusalViolation;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link ProfileCandidates} and the activation's half of {@code selectAgentProfile}
 * ({@link EffectiveReadService#profileSelection}): one session answers the candidates of the asked role under the
 * stored document; the fallback conflict, then the pin conflict, is refused naming the packs, whatever the candidates;
 * and the tag is the {@link EffectiveTag#selection} of the role and the context, which no other read shares. The
 * step-keyed half ({@link EffectiveReadService#stepProfileSelection}, FR-012) judges the step as the action context does,
 * reads the role at the step's place, and reads the candidates of that role, or of none for a step that names none.
 */
class ProfileCandidatesTest {

    private static final ActivationId ID = new ActivationId("a-1");
    private static final String SOURCE = "sha256:source";
    private static final String CLOSURE = "sha256:closure";
    private static final EffectiveTag.SelectionQuery REVIEWER = new EffectiveTag.SelectionQuery("reviewer");
    private static final EffectiveTag.StepSelectionQuery REVIEW =
            new EffectiveTag.StepSelectionQuery("software-dev", "review");
    private static final List<String> LANGUAGES = List.of("java", "python");
    private static final FacetIndex FACETS =
            new FacetIndex(List.of(new FacetIndex.Facet("built-in::language", true, LANGUAGES, Set.of())));
    private static final String NO_ENV = EnvironmentLens.normalized(Map.of(), Set.of());
    private static final String JAVA = EnvironmentLens.normalized(
            new TreeMap<>(Map.of("built-in::language", new TreeSet<>(Set.of("java")))), Set.of());

    private final InMemoryActivationRepository repository = new InMemoryActivationRepository();
    private FakeAvailablePacks packs;
    private EffectiveReadService service;
    private StoredActivation stored;

    @BeforeEach
    void setUp() {
        packs = new FakeAvailablePacks(closure(CLOSURE));
        service = new EffectiveReadService(repository, packs);
        stored = repository
                .create(
                        ID,
                        ActivationDocument.builder()
                                .packs(List.of(PackRef.of(new PackIdentifier("org-base"))))
                                .selected(ArtifactKind.AGENT_PROFILE, List.of("reviewer-renata", "reviewer-rita"))
                                .build()
                                .document())
                .orElseThrow();
    }

    private static ClosureSnapshot closure(String closureFingerprint) {
        return ClosureSnapshots.snapshot()
                .pack("org-base", "1.0.0")
                .held(ArtifactKind.AGENT_PROFILE, "reviewer-renata", "reviewer-rita")
                .fingerprint(SOURCE)
                .closureFingerprint(closureFingerprint)
                .facets(FACETS)
                .build();
    }

    private static CharterArtifact profile(String id, String pack) {
        return new CharterArtifact() {
            @Override
            public ArtifactKind kind() {
                return ArtifactKind.AGENT_PROFILE;
            }

            @Override
            public PackIdentifier packId() {
                return new PackIdentifier(pack);
            }

            @Override
            public String localId() {
                return id;
            }

            @Override
            public Optional<String> schemaVersion() {
                return Optional.empty();
            }

            @Override
            public String label() {
                return id;
            }

            @Override
            public Optional<String> description() {
                return Optional.empty();
            }
        };
    }

    private static ProfileCandidates.Candidate candidate(String id, String pack, int position, String... ancestors) {
        return new ProfileCandidates.Candidate(profile(id, pack), pack, position, ancestors.length, Set.of(ancestors));
    }

    private static ProfileCandidates tie() {
        return new ProfileCandidates(
                List.of(candidate("reviewer-renata", "built-in", 0), candidate("reviewer-rita", "org-base", 1)),
                new ProfileCandidates.Pin.None(),
                new ProfileCandidates.Fallback.Held(candidate("generic-agent", "built-in", 0), "built-in"));
    }

    // ---- the values

    @Test
    void aCandidateIsItsProfilesIdAndRefusesANegativePositionOrDepth() {
        assertThat(candidate("reviewer-rita", "org-base", 1).id()).isEqualTo("reviewer-rita");
        assertThatThrownBy(() -> new ProfileCandidates.Candidate(profile("p", "x"), "x", -1, 0, Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ProfileCandidates.Candidate(profile("p", "x"), "x", 0, -1, Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void thePinnedSpecializationsAreTheCandidatesWhoseLineageHoldsThePinnedProfile() {
        ProfileCandidates pinned = new ProfileCandidates(
                List.of(
                        candidate("implementer-ivan", "built-in", 0),
                        candidate("java-jenny", "built-in", 0, "implementer-ivan"),
                        candidate("java-spring", "project", 2, "java-jenny", "implementer-ivan"),
                        candidate("project-reviewer", "project", 2)),
                new ProfileCandidates.Pin.Pinned(
                        "implementer-ivan",
                        "project",
                        candidate("implementer-ivan", "built-in", 0).profile()),
                new ProfileCandidates.Fallback.None());

        assertThat(pinned.pinnedSpecializations()).containsExactlyInAnyOrder("java-jenny", "java-spring");
        assertThat(tie().pinnedSpecializations())
                .as("no pin, no specializations")
                .isEmpty();
        assertThat(ProfileCandidates.NONE.candidates()).isEmpty();
        assertThat(ProfileCandidates.NONE.pin()).isEqualTo(new ProfileCandidates.Pin.None());
        assertThat(ProfileCandidates.NONE.fallback()).isEqualTo(new ProfileCandidates.Fallback.None());
    }

    // ---- the read

    @Test
    void theCandidatesOfTheRoleAreTheSessionsUnderTheStoredDocumentWithTheReadsFingerprintsAndTag() {
        ProfileCandidates tie = tie();
        packs.profileCandidates((role, query) -> tie);

        EffectiveReadService.SelectionRead read = service.profileSelection(ID, REVIEWER, EnvironmentLens.NONE);

        assertThat(read.candidates()).isSameAs(tie);
        assertThat(read.candidates().candidates())
                .extracting(ProfileCandidates.Candidate::pack)
                .as("each candidate keeps the pack that holds it")
                .containsExactly("built-in", "org-base");
        assertThat(read.stored()).isEqualTo(stored);
        assertThat(read.role()).contains("reviewer");
        assertThat(read.sourceFingerprint()).isEqualTo(SOURCE);
        assertThat(read.governanceFingerprint()).isEqualTo(CLOSURE);
        assertThat(read.etag())
                .isEqualTo(EffectiveTag.selection(stored.revision(), closure(CLOSURE), REVIEWER, NO_ENV)
                        .token());
        assertThat(packs.candidateAsks()).containsExactly(Optional.of("reviewer"));
        assertThat(packs.calls()).as("one session for the whole read").isEqualTo(1);
    }

    @Test
    void anUnknownActivationIsRefusedBeforeThePacksAreRead() {
        assertThatThrownBy(() -> service.profileSelection(new ActivationId("unknown"), REVIEWER, EnvironmentLens.NONE))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refused -> assertThat(refused.code()).isEqualTo(RefusalCode.ACTIVATION_NOT_FOUND));
        assertThat(packs.calls()).isZero();
    }

    @Test
    void aFallbackConflictIsRefusedBeforeAPinConflictNamingThePacks() {
        packs.profileCandidates((role, query) -> new ProfileCandidates(
                tie().candidates(),
                new ProfileCandidates.Pin.Conflict(List.of("team-a", "team-b")),
                new ProfileCandidates.Fallback.Conflict(List.of("team-a", "team-c"))));

        assertThatThrownBy(() -> service.profileSelection(ID, REVIEWER, EnvironmentLens.NONE))
                .isInstanceOfSatisfying(CharterRefusal.class, refused -> {
                    assertThat(refused.code()).isEqualTo(RefusalCode.FALLBACK_PROFILE_CONFLICT);
                    assertThat(refused.getMessage()).contains("team-a, team-c").contains("a-1");
                });
    }

    @Test
    void aPinConflictIsRefusedNamingThePacksAndTheRole() {
        packs.profileCandidates((role, query) -> new ProfileCandidates(
                tie().candidates(), new ProfileCandidates.Pin.Conflict(List.of("team-a", "team-b")), tie().fallback()));

        assertThatThrownBy(() -> service.profileSelection(ID, REVIEWER, EnvironmentLens.NONE))
                .isInstanceOfSatisfying(CharterRefusal.class, refused -> {
                    assertThat(refused.code()).isEqualTo(RefusalCode.ROLE_PIN_CONFLICT);
                    assertThat(refused.getMessage()).contains("team-a, team-b").contains("reviewer");
                });
    }

    @Test
    void aRefusalOfTheSessionIsTheAnswerUnchanged() {
        packs.profileCandidates((role, query) -> {
            throw new CharterRefusal(RefusalCode.STALE_INPUT, "the packs changed");
        });

        assertThatThrownBy(() -> service.profileSelection(ID, REVIEWER, EnvironmentLens.NONE))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refused -> assertThat(refused.code()).isEqualTo(RefusalCode.STALE_INPUT));
    }

    // ---- the step-keyed read

    @Test
    void theStepsRoleIsReadAtItsPlaceAndItsCandidatesAreTheRolesWithTheStepsTag() {
        ProfileCandidates tie = tie();
        packs.places((type, step) -> Optional.of("built-in"));
        packs.stepRoles((type, step) -> "review".equals(step) ? Optional.of("reviewer") : Optional.empty());
        packs.profileCandidates((role, query) -> tie);

        EffectiveReadService.SelectionRead read = service.stepProfileSelection(ID, REVIEW, EnvironmentLens.NONE);

        assertThat(read.role()).contains("reviewer");
        assertThat(read.candidates()).isSameAs(tie);
        assertThat(read.sourceFingerprint()).isEqualTo(SOURCE);
        assertThat(read.governanceFingerprint()).isEqualTo(CLOSURE);
        assertThat(read.etag())
                .isEqualTo(EffectiveTag.stepSelection(stored.revision(), closure(CLOSURE), REVIEW, NO_ENV)
                        .token());
        assertThat(packs.nameChecks())
                .as("the step is judged as the action context judges it")
                .containsExactly("software-dev/review");
        assertThat(packs.candidateAsks()).containsExactly(Optional.of("reviewer"));
        assertThat(packs.calls()).as("one session for the whole read").isEqualTo(1);
    }

    @Test
    void aStepThatNamesNoRoleReadsTheCandidatesOfNoRole() {
        packs.places((type, step) -> Optional.of("built-in"));
        packs.profileCandidates((role, query) -> tie());

        EffectiveReadService.SelectionRead read = service.stepProfileSelection(
                ID, new EffectiveTag.StepSelectionQuery("software-dev", "specify"), EnvironmentLens.NONE);

        assertThat(read.role()).isEmpty();
        assertThat(packs.candidateAsks()).containsExactly(Optional.<String>empty());
    }

    @Test
    void aStepNoVersionAtItsPlaceDeclaresIsActionNotFoundBeforeAnyCandidateIsRead() {
        assertThatThrownBy(() -> service.stepProfileSelection(ID, REVIEW, EnvironmentLens.NONE))
                .isInstanceOfSatisfying(CharterRefusal.class, refused -> {
                    assertThat(refused.code()).isEqualTo(RefusalCode.ACTION_NOT_FOUND);
                    assertThat(refused.getMessage()).contains("software-dev").contains("review");
                });
        assertThat(packs.candidateAsks()).isEmpty();
    }

    @Test
    void anUnknownStepIsTheRefusalOfTheNameCheck() {
        packs.contexts(ask -> {
            throw new CharterRefusal(RefusalCode.ACTION_NOT_FOUND, "no step " + ask.action());
        });

        assertThatThrownBy(() -> service.stepProfileSelection(ID, REVIEW, EnvironmentLens.NONE))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refused -> assertThat(refused.code()).isEqualTo(RefusalCode.ACTION_NOT_FOUND));
        assertThat(packs.candidateAsks()).isEmpty();
    }

    @Test
    void aFallbackConflictRefusesTheStepKeyedReadToo() {
        packs.places((type, step) -> Optional.of("built-in"));
        packs.profileCandidates((role, query) -> new ProfileCandidates(
                tie().candidates(),
                new ProfileCandidates.Pin.None(),
                new ProfileCandidates.Fallback.Conflict(List.of("team-a", "team-c"))));

        assertThatThrownBy(() -> service.stepProfileSelection(ID, REVIEW, EnvironmentLens.NONE))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refused -> assertThat(refused.code()).isEqualTo(RefusalCode.FALLBACK_PROFILE_CONFLICT));
    }

    @Test
    void theStepSelectionTagNamesTheStepAndTheEnvAndNeverMatchesTheRoleKeyedRead() {
        ClosureSnapshot closure = closure(CLOSURE);
        Set<EffectiveTag> tags = Set.of(
                EffectiveTag.stepSelection(stored.revision(), closure, REVIEW, NO_ENV),
                EffectiveTag.stepSelection(
                        stored.revision(),
                        closure,
                        new EffectiveTag.StepSelectionQuery("software-dev", "implement"),
                        NO_ENV),
                EffectiveTag.stepSelection(
                        stored.revision(), closure, new EffectiveTag.StepSelectionQuery("research", "review"), NO_ENV),
                EffectiveTag.stepSelection(stored.revision(), closure, REVIEW, JAVA),
                EffectiveTag.selection(stored.revision(), closure, REVIEWER, NO_ENV));

        assertThat(tags).as("each step, env and read is a tag of its own").hasSize(5);
    }

    // ---- the marking (I-1 A2)

    @Test
    void eachCandidateAndTheFallbackThatWriteConditionsAreMarkedInTheStatedEnvironment() {
        packs.profileCandidates((role, query) -> tie());
        Applicability.Condition java =
                new Applicability.Condition("built-in::language", Applicability.Mode.ANY_OF, List.of("java"));
        packs.conditions((artifact, pack) -> switch (artifact.id()) {
            case "reviewer-renata", "generic-agent" -> List.of(java);
            default -> List.of();
        });

        EffectiveReadService.SelectionRead read =
                service.profileSelection(ID, REVIEWER, EnvironmentLens.of(List.of("language:python"), Set.of()));

        assertThat(read.marks()).containsOnlyKeys("reviewer-renata", "generic-agent");
        assertThat(read.marks().get("reviewer-renata").outcome()).isEqualTo(Applicability.Outcome.INAPPLICABLE);
        assertThat(read.marks().get("generic-agent").outcome()).isEqualTo(Applicability.Outcome.INAPPLICABLE);
        assertThat(read.environment().facts()).singleElement().satisfies(fact -> {
            assertThat(fact.facet()).isEqualTo("built-in::language");
            assertThat(fact.values()).containsExactly("python");
        });
        assertThat(read.etag())
                .as("the tag digests the resolved env")
                .isNotEqualTo(service.profileSelection(ID, REVIEWER, EnvironmentLens.NONE)
                        .etag());
        assertThat(service.profileSelection(ID, REVIEWER, EnvironmentLens.NONE)
                        .marks()
                        .get("reviewer-renata")
                        .outcome())
                .as("with nothing stated, a condition is open")
                .isEqualTo(Applicability.Outcome.UNDETERMINED);
    }

    @Test
    void anEnvStatementTheClosureCannotResolveIsValidationFailedBeforeTheConflicts() {
        packs.profileCandidates((role, query) -> new ProfileCandidates(
                tie().candidates(),
                new ProfileCandidates.Pin.None(),
                new ProfileCandidates.Fallback.Conflict(List.of("team-a", "team-c"))));

        assertThatThrownBy(() ->
                        service.profileSelection(ID, REVIEWER, EnvironmentLens.of(List.of("language:cobol"), Set.of())))
                .isInstanceOfSatisfying(CharterRefusal.class, refused -> {
                    assertThat(refused.code()).isEqualTo(RefusalCode.VALIDATION_FAILED);
                    assertThat(refused.violations())
                            .extracting(RefusalViolation::code)
                            .containsExactly("environment_value_unknown");
                });
    }

    // ---- the tag

    @Test
    void theSelectionTagNamesTheRoleAndTheEnvAndNoOtherReadSharesIt() {
        ClosureSnapshot closure = closure(CLOSURE);
        EffectiveTag reviewer = EffectiveTag.selection(stored.revision(), closure, REVIEWER, NO_ENV);
        Set<EffectiveTag> tags = Set.of(
                reviewer,
                EffectiveTag.selection(
                        stored.revision(), closure, new EffectiveTag.SelectionQuery("implementer"), NO_ENV),
                EffectiveTag.selection(stored.revision(), closure, REVIEWER, JAVA),
                EffectiveTag.selection(stored.revision(), closure(CLOSURE + "2"), REVIEWER, NO_ENV),
                EffectiveTag.activation(stored.revision(), closure),
                EffectiveTag.profile(
                        stored.revision(),
                        closure,
                        new EffectiveTag.ArtifactQuery(ArtifactKind.AGENT_PROFILE, "reviewer", 0)));

        assertThat(tags)
                .as("each role, env, closure and read is a tag of its own")
                .hasSize(6);
        assertThat(EffectiveTag.selection(stored.revision(), closure, REVIEWER, NO_ENV))
                .isEqualTo(reviewer);
    }
}
