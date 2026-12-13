package ai.speckitty.charter.activations.domain;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.activations.domain.ClosureSnapshot.PresetView;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Applying a preset to a document (ADR-0059 D6, ADR-0020 D6, FR-016, J3): by default each kind the preset lists gains
 * its members and keeps its selections; with {@code replace} it becomes exactly the members, mission types included; the
 * other kinds and the packs are untouched either way; a kind counts as listed only when the preset holds at least one
 * member for it (A7); {@code force} clears the deny entries of the members; {@code applied} is
 * {@link ActivationChange#of}'s, each id with whether it was added or removed (A1).
 */
class PresetRulesTest {

    private static final ArtifactRef A = new ArtifactRef(ArtifactKind.DIRECTIVE, "A");
    private static final ArtifactRef B = new ArtifactRef(ArtifactKind.DIRECTIVE, "B");
    private static final ArtifactRef C = new ArtifactRef(ArtifactKind.DIRECTIVE, "C");
    private static final ArtifactRef M = new ArtifactRef(ArtifactKind.DIRECTIVE, "M");

    private static PresetView preset(Map<ArtifactKind, Set<String>> members) {
        return new PresetView("p", members);
    }

    private static PresetView directives(String... ids) {
        return preset(Map.of(ArtifactKind.DIRECTIVE, Set.of(ids)));
    }

    private static ActivationDocument.Builder document() {
        return ActivationDocument.builder().packs(List.of(PackRef.of(new PackIdentifier("main"))));
    }

    @Test
    void aListedKindIsReplacedByExactlyTheMembersAndAnUnlistedOneIsUntouched() {
        ActivationDocument before = document()
                .selected(ArtifactKind.DIRECTIVE, List.of("A"))
                .selected(ArtifactKind.TACTIC, List.of("t"))
                .build()
                .document();
        PresetView team = preset(Map.of(ArtifactKind.DIRECTIVE, Set.of("C", "B")));

        ActivationChange change = PresetRules.apply(before, team, false, true);

        ActivationDocument after = change.after();
        assertThat(after.selected(ArtifactKind.DIRECTIVE).orElseThrow()).containsExactly("B", "C");
        assertThat(after.selected(ArtifactKind.TACTIC).orElseThrow()).containsExactly("t");
        assertThat(after.packs()).isEqualTo(before.packs());
        assertThat(change.applied())
                .as("A was removed, B and C added (A1, J3)")
                .containsExactly(
                        ActivationChange.Applied.removed(A),
                        ActivationChange.Applied.added(B),
                        ActivationChange.Applied.added(C));
        assertThat(change.cleared()).isEmpty();
        assertThat(change.skipped()).isEqualTo(SkippedReport.empty());
    }

    @Test
    void byDefaultTheMembersJoinEachListedKindAndEverySelectionIsKept() {
        // J3: a composer selected 024, 030 and a tactic, a modifier 032; an additive preset keeps all four.
        ActivationDocument before = document()
                .selected(ArtifactKind.DIRECTIVE, List.of("DIRECTIVE_024", "DIRECTIVE_030", "DIRECTIVE_032"))
                .selected(ArtifactKind.TACTIC, List.of("autonomous-operation-protocol"))
                .build()
                .document();
        PresetView minimal = preset(Map.of(
                ArtifactKind.DIRECTIVE, Set.of("DIRECTIVE_010", "DIRECTIVE_024"),
                ArtifactKind.TACTIC, Set.of("tdd-red-green-refactor")));

        ActivationChange change = PresetRules.apply(before, minimal, false, false);

        assertThat(change.after().selected(ArtifactKind.DIRECTIVE).orElseThrow())
                .containsExactly("DIRECTIVE_010", "DIRECTIVE_024", "DIRECTIVE_030", "DIRECTIVE_032");
        assertThat(change.after().selected(ArtifactKind.TACTIC).orElseThrow())
                .containsExactly("autonomous-operation-protocol", "tdd-red-green-refactor");
        assertThat(change.applied())
                .as("only the additions, each added")
                .containsExactly(
                        ActivationChange.Applied.added(new ArtifactRef(ArtifactKind.DIRECTIVE, "DIRECTIVE_010")),
                        ActivationChange.Applied.added(new ArtifactRef(ArtifactKind.TACTIC, "tdd-red-green-refactor")));
    }

    @Test
    void replaceMakesEachListedKindExactlyTheMembersAndReportsTheRemovals() {
        ActivationDocument before = document()
                .selected(ArtifactKind.DIRECTIVE, List.of("DIRECTIVE_024", "DIRECTIVE_030", "DIRECTIVE_032"))
                .selected(ArtifactKind.TACTIC, List.of("autonomous-operation-protocol"))
                .selected(ArtifactKind.STYLEGUIDE, List.of("kept"))
                .build()
                .document();
        PresetView minimal = preset(Map.of(
                ArtifactKind.DIRECTIVE, Set.of("DIRECTIVE_010", "DIRECTIVE_024"),
                ArtifactKind.TACTIC, Set.of("tdd-red-green-refactor")));

        ActivationChange change = PresetRules.apply(before, minimal, false, true);

        assertThat(change.after().selected(ArtifactKind.DIRECTIVE).orElseThrow())
                .containsExactly("DIRECTIVE_010", "DIRECTIVE_024");
        assertThat(change.after().selected(ArtifactKind.TACTIC).orElseThrow())
                .containsExactly("tdd-red-green-refactor");
        assertThat(change.after().selected(ArtifactKind.STYLEGUIDE).orElseThrow())
                .as("a kind the preset does not list is untouched")
                .containsExactly("kept");
        assertThat(change.applied())
                .containsExactly(
                        ActivationChange.Applied.added(new ArtifactRef(ArtifactKind.DIRECTIVE, "DIRECTIVE_010")),
                        ActivationChange.Applied.removed(new ArtifactRef(ArtifactKind.DIRECTIVE, "DIRECTIVE_030")),
                        ActivationChange.Applied.removed(new ArtifactRef(ArtifactKind.DIRECTIVE, "DIRECTIVE_032")),
                        ActivationChange.Applied.removed(
                                new ArtifactRef(ArtifactKind.TACTIC, "autonomous-operation-protocol")),
                        ActivationChange.Applied.added(new ArtifactRef(ArtifactKind.TACTIC, "tdd-red-green-refactor")));
    }

    @Test
    void aPresetNeverChangesThePacksOrTheEnvironmentFactsInEitherMode() {
        ActivationDocument before = ActivationDocument.builder()
                .packs(List.of(
                        PackRef.of(new PackIdentifier("main")), PackRef.pinned(new PackIdentifier("pinned"), "1.2.0")))
                .selected(ArtifactKind.DIRECTIVE, List.of("A"))
                .fact("foundation::language", List.of("java"))
                .build()
                .document();

        for (boolean replace : List.of(false, true)) {
            for (boolean force : List.of(false, true)) {
                ActivationDocument after = PresetRules.apply(before, directives("B"), force, replace)
                        .after();
                assertThat(after.packs()).isEqualTo(before.packs());
                assertThat(after.facts()).isEqualTo(before.facts());
            }
        }
    }

    @Test
    void anAbsentMissionTypeListStaysAbsentWhenThePresetListsNone() {
        ActivationDocument before = document().build().document();

        ActivationChange change = PresetRules.apply(before, directives("A"), false, false);

        assertThat(change.after().selected(ArtifactKind.MISSION_TYPE)).isEmpty();
    }

    @Test
    void anEmptyMemberListIsNotListedSoTheDocumentsListStays() {
        ActivationDocument before =
                document().selected(ArtifactKind.TACTIC, List.of("t")).build().document();
        PresetView emptyTactics = preset(Map.of(ArtifactKind.TACTIC, Set.of(), ArtifactKind.DIRECTIVE, Set.of("A")));

        ActivationChange change = PresetRules.apply(before, emptyTactics, false, true);

        assertThat(change.after().selected(ArtifactKind.TACTIC).orElseThrow()).containsExactly("t");
        assertThat(change.appliedRefs()).containsExactly(A);
    }

    @Test
    void listedMissionTypesReplaceTheDocumentsWhenAskedAndTheDroppedOneIsAppliedAsRemoved() {
        ActivationDocument before = document()
                .selected(ArtifactKind.MISSION_TYPE, List.of("old-type"))
                .build()
                .document();
        PresetView missionTypes = preset(Map.of(ArtifactKind.MISSION_TYPE, Set.of("software-dev")));

        ActivationChange change = PresetRules.apply(before, missionTypes, false, true);
        ActivationChange added = PresetRules.apply(before, missionTypes, false, false);

        assertThat(change.after().selected(ArtifactKind.MISSION_TYPE).orElseThrow())
                .containsExactly("software-dev");
        assertThat(change.applied())
                .containsExactly(
                        ActivationChange.Applied.removed(new ArtifactRef(ArtifactKind.MISSION_TYPE, "old-type")),
                        ActivationChange.Applied.added(new ArtifactRef(ArtifactKind.MISSION_TYPE, "software-dev")));
        assertThat(added.after().selected(ArtifactKind.MISSION_TYPE).orElseThrow())
                .containsExactly("old-type", "software-dev");
        assertThat(added.applied())
                .containsExactly(
                        ActivationChange.Applied.added(new ArtifactRef(ArtifactKind.MISSION_TYPE, "software-dev")));
    }

    @Test
    void skillsAndGlossariesAreAppliedLikeAnyKindAndForceClearsTheirDenies() {
        // FR-041 (Q3): a preset may name any kind; nothing strips skills or glossary contexts from it.
        ActivationDocument before = document()
                .selected(ArtifactKind.SKILL, List.of("old-skill"))
                .deactivated(ArtifactKind.GLOSSARY, List.of("core-terms"))
                .build()
                .document();
        PresetView preset = preset(Map.of(
                ArtifactKind.SKILL, Set.of("pr-review"),
                ArtifactKind.GLOSSARY, Set.of("core-terms"),
                ArtifactKind.MISSION_TYPE, Set.of("software-dev")));

        ActivationChange denied = PresetRules.apply(before, preset, false, true);
        ActivationChange forced = PresetRules.apply(before, preset, true, true);

        assertThat(denied.after().selected(ArtifactKind.SKILL).orElseThrow()).containsExactly("pr-review");
        assertThat(denied.after().selected(ArtifactKind.GLOSSARY)).isEmpty();
        assertThat(denied.after().deactivated(ArtifactKind.GLOSSARY)).containsExactly("core-terms");
        assertThat(forced.after().selected(ArtifactKind.GLOSSARY).orElseThrow()).containsExactly("core-terms");
        assertThat(forced.after().deactivated(ArtifactKind.GLOSSARY)).isEmpty();
        assertThat(forced.appliedRefs())
                .contains(
                        new ArtifactRef(ArtifactKind.SKILL, "old-skill"),
                        new ArtifactRef(ArtifactKind.SKILL, "pr-review"),
                        new ArtifactRef(ArtifactKind.GLOSSARY, "core-terms"),
                        new ArtifactRef(ArtifactKind.MISSION_TYPE, "software-dev"));
        assertThat(forced.cleared()).containsExactly(new ArtifactRef(ArtifactKind.GLOSSARY, "core-terms"));
    }

    @Test
    void unlistedMissionTypesAreUntouched() {
        ActivationDocument before = document()
                .selected(ArtifactKind.MISSION_TYPE, List.of("old-type"))
                .build()
                .document();

        for (boolean replace : List.of(false, true)) {
            ActivationChange change = PresetRules.apply(before, directives("A"), false, replace);

            assertThat(change.after().selected(ArtifactKind.MISSION_TYPE).orElseThrow())
                    .containsExactly("old-type");
        }
    }

    @Test
    void withoutForceADeniedMemberIsNotSelectedAndItsDenyEntryStays() {
        ActivationDocument before = document()
                .deactivated(ArtifactKind.DIRECTIVE, List.of("M"))
                .build()
                .document();

        ActivationChange change = PresetRules.apply(before, directives("B", "M"), false, false);

        assertThat(change.after().selected(ArtifactKind.DIRECTIVE).orElseThrow())
                .containsExactly("B");
        assertThat(change.after().deactivated(ArtifactKind.DIRECTIVE)).containsExactly("M");
        assertThat(change.appliedRefs()).containsExactly(B);
        assertThat(change.cleared()).isEmpty();
    }

    @Test
    void withoutForceAKindWhoseMembersAreAllDeniedSelectsNoneOfTheKind() {
        ActivationDocument before = document()
                .selected(ArtifactKind.DIRECTIVE, List.of("A"))
                .deactivated(ArtifactKind.DIRECTIVE, List.of("M"))
                .build()
                .document();

        ActivationChange change = PresetRules.apply(before, directives("M"), false, true);

        assertThat(change.after().selected(ArtifactKind.DIRECTIVE))
                .as("an emptied allow list is none of the kind, stored absent (FR-042)")
                .isEmpty();
        assertThat(change.applied()).containsExactly(ActivationChange.Applied.removed(A));
    }

    @Test
    void withForceTheMembersDenyEntriesAreClearedAndAnEmptiedDenyListIsDropped() {
        ActivationDocument before = document()
                .deactivated(ArtifactKind.DIRECTIVE, List.of("M"))
                .deactivated(ArtifactKind.TACTIC, List.of("x"))
                .build()
                .document();

        ActivationChange change = PresetRules.apply(before, directives("B", "M"), true, false);

        assertThat(change.after().selected(ArtifactKind.DIRECTIVE).orElseThrow())
                .containsExactly("B", "M");
        assertThat(change.after().deactivated()).containsOnlyKeys(ArtifactKind.TACTIC);
        assertThat(change.cleared()).containsExactly(M);
        assertThat(change.applied())
                .as("M's deny entry left and M was selected: one entry, added")
                .containsExactly(ActivationChange.Applied.added(B), ActivationChange.Applied.added(M));
    }

    @Test
    void forceClearsNoDenyEntryOfAnIdThePresetDoesNotList() {
        ActivationDocument before = document()
                .deactivated(ArtifactKind.DIRECTIVE, List.of("C"))
                .build()
                .document();

        ActivationChange change = PresetRules.apply(before, directives("B"), true, false);

        assertThat(change.after().deactivated(ArtifactKind.DIRECTIVE)).containsExactly("C");
        assertThat(change.cleared()).isEmpty();
    }

    @Test
    void aPresetNeverAddsADenyEntrySoItsMustHaveFloorCannotBeBroken() {
        // The must-have items are the floor; a preset only removes deny entries, so no 409 arises from one.
        ActivationDocument before = document()
                .deactivated(ArtifactKind.DIRECTIVE, List.of("M"))
                .build()
                .document();
        PresetView governing = new PresetView("g", Map.of(ArtifactKind.DIRECTIVE, Set.of("RQ")));

        for (boolean replace : List.of(false, true)) {
            for (boolean force : List.of(false, true)) {
                ActivationDocument after =
                        PresetRules.apply(before, governing, force, replace).after();
                assertThat(after.deactivated()).isEqualTo(before.deactivated());
                assertThat(after.selected(ArtifactKind.DIRECTIVE).orElseThrow()).containsExactly("RQ");
            }
        }
    }

    @Test
    void applyingThePresetAgainChangesNothing() {
        ActivationDocument before = document()
                .selected(ArtifactKind.DIRECTIVE, List.of("A"))
                .fact("foundation::language", List.of("java"))
                .build()
                .document();
        PresetView team =
                preset(Map.of(ArtifactKind.DIRECTIVE, Set.of("B", "C"), ArtifactKind.MISSION_TYPE, Set.of("research")));

        for (boolean replace : List.of(false, true)) {
            ActivationDocument once =
                    PresetRules.apply(before, team, false, replace).after();
            ActivationChange twice = PresetRules.apply(once, team, false, replace);

            assertThat(twice.after()).isEqualTo(once);
            assertThat(twice.applied()).isEmpty();
            assertThat(once.facts()).containsOnlyKeys("foundation::language");
            assertThat(once.facts().get("foundation::language")).containsExactly("java");
        }
    }
}
