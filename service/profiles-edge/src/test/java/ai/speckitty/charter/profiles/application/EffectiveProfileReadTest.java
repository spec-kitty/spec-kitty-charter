package ai.speckitty.charter.profiles.application;

import static ai.speckitty.charter.profiles.application.ProfileFixtures.active;
import static ai.speckitty.charter.profiles.application.ProfileFixtures.effectiveRead;
import static ai.speckitty.charter.profiles.application.ProfileFixtures.effectiveRequires;
import static ai.speckitty.charter.profiles.application.ProfileFixtures.urn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.RelationType;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The values of the activation-scoped profile read: what they refuse, what they copy and which entries they link. */
class EffectiveProfileReadTest {

    @Test
    void anEntryIsLinkedOnlyWhenItsKindHasAPackScopedRead() {
        EffectiveProfileRead read = effectiveRead();

        assertThat(read.linksArtifact(effectiveRequires("directive:D", "main"))).isTrue();
        assertThat(read.linksArtifact(effectiveRequires("styleguide:S", "main")))
                .isTrue();
        assertThat(read.linksArtifact(effectiveRequires("procedure:Q", "main"))).isFalse();
        assertThat(read.linksArtifact(effectiveRequires("glossary_context:G", "main")))
                .isFalse();
    }

    @Test
    void anEntryIsLinkedWhateverItsStateIs() {
        EffectiveProfileRead.Facts inactive = new EffectiveProfileRead.Facts(
                urn("directive:D"),
                new PackIdentifier("main"),
                PackLevel.ORG,
                "inactive",
                false,
                "open",
                "not_selected",
                List.of(),
                List.of(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty());

        assertThat(effectiveRead()
                        .linksArtifact(new EffectiveProfileRead.Entry(
                                inactive, GovernanceEntry.Step.SUGGESTS, urn("agent_profile:P"), 1, EdgeWords.NONE)))
                .isTrue();
    }

    @Test
    void anEntryHasTheRelationOfItsStep() {
        assertThat(effectiveRequires("directive:D", "main").relation()).isEqualTo(RelationType.REQUIRES);
        assertThat(new EffectiveProfileRead.Entry(
                                active("directive:D", "main"),
                                GovernanceEntry.Step.SUGGESTS,
                                urn("agent_profile:P"),
                                1,
                                EdgeWords.NONE)
                        .relation())
                .isEqualTo(RelationType.SUGGESTS);
    }

    @Test
    void anEntryIsAtLeastOneHopFromTheProfile() {
        assertThatThrownBy(() -> new EffectiveProfileRead.Entry(
                        active("directive:D", "main"),
                        GovernanceEntry.Step.REQUIRES,
                        urn("agent_profile:P"),
                        0,
                        EdgeWords.NONE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least one hop");
    }

    @Test
    void theListsAreCopiedSoALaterChangeOfTheCallersListIsNotTheReads() {
        List<EffectiveProfileRead.Entry> entries = new ArrayList<>(List.of(effectiveRequires("directive:D", "main")));
        List<ArtifactKind> kinds = new ArrayList<>(List.of(ArtifactKind.DIRECTIVE));
        EffectiveProfileRead read = new EffectiveProfileRead(
                ProfileFixtures.leanProfile("main", "P"),
                "a-1",
                "r",
                "g",
                "s",
                active("agent_profile:P", "main"),
                entries,
                kinds,
                List.of(),
                List.of());

        entries.clear();
        kinds.clear();

        assertThat(read.governance()).hasSize(1);
        assertThat(read.linkableKinds()).containsExactly(ArtifactKind.DIRECTIVE);
    }

    @Test
    void everyFieldIsRequired() {
        EffectiveProfileRead ok = effectiveRead();
        assertThatThrownBy(() -> new EffectiveProfileRead(
                        null, "a", "r", "g", "s", ok.winner(), List.of(), List.of(), List.of(), List.of()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EffectiveProfileRead(
                        ok.profile(), null, "r", "g", "s", ok.winner(), List.of(), List.of(), List.of(), List.of()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EffectiveProfileRead(
                        ok.profile(), "a", null, "g", "s", ok.winner(), List.of(), List.of(), List.of(), List.of()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EffectiveProfileRead(
                        ok.profile(), "a", "r", null, "s", ok.winner(), List.of(), List.of(), List.of(), List.of()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EffectiveProfileRead(
                        ok.profile(), "a", "r", "g", null, ok.winner(), List.of(), List.of(), List.of(), List.of()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EffectiveProfileRead(
                        ok.profile(), "a", "r", "g", "s", null, List.of(), List.of(), List.of(), List.of()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EffectiveProfileRead(
                        ok.profile(), "a", "r", "g", "s", ok.winner(), null, List.of(), List.of(), List.of()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EffectiveProfileRead(
                        ok.profile(), "a", "r", "g", "s", ok.winner(), List.of(), null, List.of(), List.of()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EffectiveProfileRead(
                        ok.profile(), "a", "r", "g", "s", ok.winner(), List.of(), List.of(), null, List.of()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EffectiveProfileRead(
                        ok.profile(), "a", "r", "g", "s", ok.winner(), List.of(), List.of(), List.of(), null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void anAncestorIsAtLeastOneHopAway() {
        assertThat(new EffectiveProfileRead.Lineage("implementer-ivan", "built-in", 1).depth())
                .isEqualTo(1);
        assertThatThrownBy(() -> new EffectiveProfileRead.Lineage("implementer-ivan", "built-in", 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new EffectiveProfileRead.Lineage(null, "built-in", 1))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EffectiveProfileRead.Lineage("implementer-ivan", null, 1))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void theFactsOfAnArtifactAreRequired() {
        for (int member = 0; member < 12; member++) {
            if (member == 4) {
                continue; // required is a boolean
            }
            int absent = member;
            assertThatThrownBy(() -> factsWithout(absent))
                    .as("the member %d is required", absent)
                    .isInstanceOf(NullPointerException.class);
        }
    }

    /** Facts with the member at {@code absent}, in the record's order, null. */
    private static EffectiveProfileRead.Facts factsWithout(int absent) {
        return new EffectiveProfileRead.Facts(
                absent == 0 ? null : urn("directive:D"),
                absent == 1 ? null : new PackIdentifier("main"),
                absent == 2 ? null : PackLevel.ORG,
                absent == 3 ? null : "active",
                false,
                absent == 5 ? null : "open",
                absent == 6 ? null : "selected",
                absent == 7 ? null : List.of(),
                absent == 8 ? null : List.of(),
                absent == 9 ? null : Optional.empty(),
                absent == 10 ? null : Optional.empty(),
                absent == 11 ? null : Optional.empty());
    }
}
