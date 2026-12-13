package ai.speckitty.charter.activations.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.activations.domain.ActivationDocument;
import ai.speckitty.charter.activations.domain.ActivationId;
import ai.speckitty.charter.activations.domain.ArtifactRef;
import ai.speckitty.charter.activations.domain.ClosureSnapshots;
import ai.speckitty.charter.activations.domain.EffectiveSet;
import ai.speckitty.charter.activations.domain.MergedSnapshot.ArtifactState;
import ai.speckitty.charter.activations.domain.MergedSnapshot.InForceAnswer;
import ai.speckitty.charter.activations.domain.MergedSnapshot.InForceQuery;
import ai.speckitty.charter.activations.domain.PackRef;
import ai.speckitty.charter.activations.domain.StoredActivation;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.transport.ScopeMissingException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The compose guarantee (B2-3) in the shared write flow: a write by a caller without composing authority is judged by
 * its effect before it is stored, and refused {@code activation:compose} when it would undermine an established choice;
 * the same write by a caller with it is stored. The closure holds directives T and E, E overriding T when both are
 * selected, and P, which overrides nothing.
 */
class ActivationWritesComposeGuaranteeTest {

    private static final ActivationId ID = new ActivationId("a-1");
    private static final ArtifactRef T = new ArtifactRef(ArtifactKind.DIRECTIVE, "T");
    private static final ArtifactRef E = new ArtifactRef(ArtifactKind.DIRECTIVE, "E");
    private static final ArtifactRef P = new ArtifactRef(ArtifactKind.DIRECTIVE, "P");

    private final CountingRepository repository = new CountingRepository();
    private FakeAvailablePacks packs;

    @BeforeEach
    void setUp() {
        packs = new FakeAvailablePacks(ClosureSnapshots.snapshot()
                .pack("main", "1.0.0")
                .held(ArtifactKind.DIRECTIVE, "T", "E", "P")
                .build());
        packs.resolves(ActivationWritesComposeGuaranteeTest::resolve);
    }

    private static InForceAnswer resolve(InForceQuery query) {
        Map<ArtifactRef, ArtifactState> states = new LinkedHashMap<>();
        for (ArtifactRef ref : List.of(E, P, T)) {
            boolean overridden = ref.equals(T) && query.selected().contains(E);
            boolean active = query.selected().contains(ref) && !overridden;
            states.put(
                    ref,
                    new ArtifactState(
                            ref,
                            active ? EffectiveSet.State.ACTIVE : EffectiveSet.State.INACTIVE,
                            overridden
                                    ? EffectiveSet.Reason.OVERRIDDEN
                                    : active ? EffectiveSet.Reason.SELECTED : EffectiveSet.Reason.NOT_SELECTED,
                            false,
                            List.of(),
                            overridden ? List.of(E) : List.of(),
                            Optional.empty()));
        }
        return new InForceAnswer(states, List.of(), List.of(), List.of(), List.of(), List.of(), Map.of());
    }

    private ActivationSelectionService selections(WriteAuthority authority) {
        return new ActivationSelectionService(
                new ActivationWrites(repository, packs, WriteCoordination.NONE, authority));
    }

    private StoredActivation stored(ActivationDocument.Builder builder) {
        return repository
                .create(
                        ID,
                        builder.packs(List.of(PackRef.of(new PackIdentifier("main"))))
                                .build()
                                .document())
                .orElseThrow();
    }

    private static String quoted(StoredActivation stored) {
        return "\"" + stored.revision().token() + "\"";
    }

    private ActivationWrites.Outcome select(WriteAuthority authority, String id, StoredActivation before) {
        return selections(authority).select(ID, "directive", id, Optional.empty(), false, List.of(), quoted(before));
    }

    @Test
    void aModifierMayAddWhatDisturbsNoEstablishedChoice() {
        StoredActivation before = stored(ActivationDocument.builder().selected(ArtifactKind.DIRECTIVE, List.of("T")));

        ActivationWrites.Outcome outcome = select(WriteAuthority.MODIFYING, "P", before);

        assertThat(outcome.stored().revision()).isNotEqualTo(before.revision());
        assertThat(outcome.change().appliedRefs()).containsExactly(P);
    }

    @Test
    void aModifiersAdditionThatOverridesAnEstablishedChoiceIsRefusedAndNothingIsStored() {
        StoredActivation before = stored(ActivationDocument.builder().selected(ArtifactKind.DIRECTIVE, List.of("T")));

        assertThatThrownBy(() -> select(WriteAuthority.MODIFYING, "E", before))
                .isInstanceOfSatisfying(ScopeMissingException.class, missing -> {
                    assertThat(missing.scopes()).isEqualTo("activation:compose");
                    assertThat(missing.reason()).contains("directive:T would be overridden by directive:E");
                });
        assertThat(repository.find(ID).orElseThrow()).isEqualTo(before);
    }

    @Test
    void aModifiersWriteRefusedForItsContentIsRefusedForThatBeforeItsEffectIsJudged() {
        // The 403 of the compose guarantee comes after the content's refusals: a write that would both undermine an
        // established choice and fail to compose answers its content's refusal, whatever the token.
        CharterRefusal slotMissing = new CharterRefusal(
                RefusalCode.PROMPT_SLOT_MISSING,
                "step_enhancement:x fills a slot the prompt in force does not declare");
        packs.composes(query -> query.selected().contains(E) ? Optional.of(slotMissing) : Optional.empty());
        StoredActivation before = stored(ActivationDocument.builder().selected(ArtifactKind.DIRECTIVE, List.of("T")));

        assertThatThrownBy(() -> select(WriteAuthority.MODIFYING, "E", before)).isSameAs(slotMissing);
        assertThat(repository.find(ID).orElseThrow()).isEqualTo(before);
    }

    @Test
    void aComposerMakesTheSameAddition() {
        StoredActivation before = stored(ActivationDocument.builder().selected(ArtifactKind.DIRECTIVE, List.of("T")));

        ActivationWrites.Outcome outcome = select(WriteAuthority.COMPOSING, "E", before);

        assertThat(outcome.change().appliedRefs()).containsExactly(E);
        assertThat(repository.find(ID).orElseThrow().document().selected(ArtifactKind.DIRECTIVE))
                .contains(new TreeSet<>(List.of("E", "T")));
    }

    @Test
    void aModifiersSelectOfAnExcludedArtifactClearsAnEstablishedExclusionAndIsRefused() {
        StoredActivation before =
                stored(ActivationDocument.builder().deactivated(ArtifactKind.DIRECTIVE, List.of("P")));

        assertThatThrownBy(() -> select(WriteAuthority.MODIFYING, "P", before))
                .isInstanceOfSatisfying(
                        ScopeMissingException.class,
                        missing ->
                                assertThat(missing.reason()).contains("the exclusion of directive:P would be cleared"));
        assertThat(repository.find(ID).orElseThrow()).isEqualTo(before);
    }

    @Test
    void aModifiersNoOpIsNotJudged() {
        StoredActivation before =
                stored(ActivationDocument.builder().selected(ArtifactKind.DIRECTIVE, List.of("T", "E")));

        ActivationWrites.Outcome outcome = select(WriteAuthority.MODIFYING, "E", before);

        assertThat(outcome.stored()).isEqualTo(before);
        assertThat(outcome.change().applied()).isEmpty();
    }

    @Test
    void aModifiersAdditionThatOverridesARequiredArtifactIsRefusedAndAComposersIsStored() {
        packs.resolves(query -> {
            boolean overridden = query.selected().contains(E);
            ArtifactState required = new ArtifactState(
                    T,
                    overridden ? EffectiveSet.State.INACTIVE : EffectiveSet.State.ACTIVE,
                    overridden ? EffectiveSet.Reason.OVERRIDDEN : EffectiveSet.Reason.REQUIRED,
                    true,
                    overridden ? List.of(E) : List.of(),
                    overridden ? List.of(E) : List.of(),
                    Optional.empty());
            return new InForceAnswer(
                    Map.of(T, required), List.of(), List.of(), List.of(), List.of(), List.of(), Map.of());
        });
        StoredActivation before = stored(ActivationDocument.builder());

        assertThatThrownBy(() -> select(WriteAuthority.MODIFYING, "E", before))
                .isInstanceOfSatisfying(
                        ScopeMissingException.class,
                        missing -> assertThat(missing.reason())
                                .contains("directive:T would be overridden by directive:E"));
        assertThat(repository.find(ID).orElseThrow()).isEqualTo(before);
        assertThat(select(WriteAuthority.COMPOSING, "E", before).change().appliedRefs())
                .containsExactly(E);
    }
}
