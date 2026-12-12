package ai.speckitty.charter.packs.infra.storage;

import static ai.speckitty.charter.packs.infra.storage.PackFixtures.ALPHA_FILE;
import static ai.speckitty.charter.packs.infra.storage.PackFixtures.BETA_FILE;
import static ai.speckitty.charter.packs.infra.storage.PackFixtures.BROKEN_FILE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackOverride;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.guidance.Guidance;
import ai.speckitty.charter.packs.domain.PackElementViolation;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * NFR-004 / FR-012: the semantic round-trip of a pack at the persistence-shape level. The fidelity assertion is the
 * value equality of the DSOs, checked against fixture literals (so a field the reader drops fails) and across a write
 * to a fresh directory (so a field the writer drops fails). Distinct from the byte-level {@code OpenPacksRoundTripTest}.
 */
class PackRoundTripTest {

    private static final PackIdentifier PACK = new PackIdentifier("pack-a");

    private static final PackDirectory PACK_DIRECTORY = PackDirectory.of(PACK);
    private static final String ALPHA_ID = "alpha-tactic";
    private static final String BETA_ID = "beta-tactic";

    private static final PackDescriptorDso PACK_A_DESCRIPTOR = new PackDescriptorDso(
            "01M5DEH8R0VNDTR1PF1XTVRE0A",
            "1.2.3",
            Optional.empty(),
            "roundtrip-a",
            Optional.of("org"),
            Optional.of(">=1.0"),
            Optional.of("drg/fragment.yaml"),
            Optional.empty(),
            List.of(),
            List.of(),
            Optional.empty());

    private static final TacticDso ALPHA = new TacticDso(
            ALPHA_ID,
            "1.0",
            "Alpha tactic",
            List.of(
                    new TacticDso.Step(
                            "First step",
                            Optional.of("Do the first thing."),
                            List.of("first example", "second example")),
                    new TacticDso.Step("Second step", Optional.empty(), List.of())),
            Optional.of("Prove that every field survives."),
            Optional.empty(),
            List.of("drifts silently", "drops a field"),
            List.of(),
            Guidance.NONE);

    private static final TacticDso BETA = new TacticDso(
            BETA_ID,
            "1.0",
            "Beta tactic",
            List.of(new TacticDso.Step("Only step", Optional.empty(), List.of())),
            Optional.empty(),
            Optional.empty(),
            List.of(),
            List.of(),
            Guidance.NONE);

    private static FilesystemPackStore storeOver(Path root) {
        return new FilesystemPackStore(root, new YamlSerializationStrategy());
    }

    private static List<TacticDso> tactics(FilesystemPackStore.PackRead read) {
        return read.dsos(TacticBinding.INSTANCE);
    }

    private static FilesystemPackStore.PackRead withTactics(
            PackDescriptorDso descriptor, List<TacticDso> tactics, List<PackElementViolation> violations) {
        List<FilesystemPackStore.Stored<?>> stored = tactics.stream()
                .<FilesystemPackStore.Stored<?>>map(t -> new FilesystemPackStore.Stored<>(t.id() + ".tactic.yaml", t))
                .toList();
        return new FilesystemPackStore.PackRead(descriptor, Map.of(ArtifactKind.TACTIC, stored), violations);
    }

    private static TacticDso tactic(FilesystemPackStore.PackRead read, String id) {
        return tactics(read).stream()
                .filter(t -> t.id().equals(id))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no tactic " + id + " in " + tactics(read)));
    }

    /**
     * Writes everything {@code original} holds into a fresh pack directory that has none of its content: a
     * placeholder {@code pack.yaml} and an id-only placeholder per tactic file (a write replaces by id only).
     */
    private static FilesystemPackStore.PackRead roundTrip(FilesystemPackStore.PackRead original, Path fresh)
            throws IOException {
        Path pack = Files.createDirectories(fresh.resolve(PACK.value()));
        Files.writeString(pack.resolve("pack.yaml"), "pack_id: 01ARWG13C000000P1ACEH01DER\n");
        for (TacticDso tactic : tactics(original)) {
            Files.writeString(pack.resolve(tactic.id() + ".tactic.yaml"), "id: " + tactic.id() + "\n");
        }
        FilesystemPackStore store = storeOver(fresh);
        store.writeDescriptor(PACK_DIRECTORY, original.descriptor());
        tactics(original).forEach(t -> store.write(PACK_DIRECTORY, TacticBinding.INSTANCE, t));
        return store.read(PACK_DIRECTORY);
    }

    /** The literal oracle: read values are the fixture's, so a field the reader drops fails here. */
    @Test
    void aFixturePackReadsAsTheFixtureLiterals(@TempDir Path host) throws IOException {
        PackFixtures.copyOf("pack-a", host);

        FilesystemPackStore.PackRead read = storeOver(host).read(PACK_DIRECTORY);

        assertThat(read.descriptor()).isEqualTo(PACK_A_DESCRIPTOR);
        assertThat(tactics(read)).containsExactly(ALPHA, BETA);
    }

    /** The oracle bites: dropping one nested example from the literal makes it differ from what was read. */
    @Test
    void theLiteralOracleDistinguishesADroppedNestedExample(@TempDir Path host) throws IOException {
        PackFixtures.copyOf("pack-a", host);
        TacticDso readAlpha = tactic(storeOver(host).read(PACK_DIRECTORY), ALPHA_ID);
        List<TacticDso.Step> withoutNested = List.of(
                new TacticDso.Step("First step", Optional.of("Do the first thing."), List.of("first example")),
                readAlpha.steps().get(1));
        TacticDso droppedField = new TacticDso(
                readAlpha.id(),
                readAlpha.schemaVersion(),
                readAlpha.name(),
                withoutNested,
                readAlpha.purpose(),
                readAlpha.notes(),
                readAlpha.failureModes(),
                readAlpha.appliesToLanguages(),
                Guidance.NONE);

        assertThat(droppedField).isNotEqualTo(readAlpha);
        assertThat(readAlpha).isEqualTo(ALPHA);
    }

    /** FR-012: the descriptor and every valid tactic survive a write to a fresh directory, order and duplicates too. */
    @Test
    void aWrittenPackRefetchesEqualToTheOriginal(@TempDir Path host) throws IOException {
        PackFixtures.copyOf("pack-a", host.resolve("source"));
        FilesystemPackStore.PackRead original =
                storeOver(host.resolve("source")).read(PACK_DIRECTORY);

        FilesystemPackStore.PackRead refetched = roundTrip(original, host.resolve("fresh"));

        assertThat(tactics(refetched)).isEqualTo(tactics(original));
        assertThat(refetched.descriptor()).isEqualTo(original.descriptor());
        // pack_drg would be deleted by a from-scratch writer that did not model it.
        assertThat(refetched.descriptor().packDrg()).contains("drg/fragment.yaml");
        // The order of a step's examples.
        assertThat(tactic(refetched, ALPHA_ID).steps().get(0).examples())
                .containsExactly("first example", "second example");
        // Present optionals stay present, absent ones stay absent.
        assertThat(tactic(refetched, ALPHA_ID).purpose()).contains("Prove that every field survives.");
        assertThat(tactic(refetched, ALPHA_ID).notes()).isEmpty();
    }

    /** Mutation control for the test above: a mutated DSO refetches differently, so the write path is load-bearing. */
    @Test
    void aMutatedTacticWrittenToAFreshPackRefetchesDifferently(@TempDir Path host) throws IOException {
        PackFixtures.copyOf("pack-a", host.resolve("source"));
        FilesystemPackStore.PackRead original =
                storeOver(host.resolve("source")).read(PACK_DIRECTORY);
        TacticDso alpha = tactic(original, ALPHA_ID);
        TacticDso mutated = new TacticDso(
                alpha.id(),
                alpha.schemaVersion(),
                "Alpha tactic, renamed",
                alpha.steps(),
                alpha.purpose(),
                alpha.notes(),
                alpha.failureModes(),
                alpha.appliesToLanguages(),
                Guidance.NONE);
        FilesystemPackStore.PackRead withMutation = withTactics(
                original.descriptor(),
                tactics(original).stream()
                        .map(t -> t.id().equals(ALPHA_ID) ? mutated : t)
                        .toList(),
                original.violations());

        FilesystemPackStore.PackRead refetched = roundTrip(withMutation, host.resolve("fresh"));

        assertThat(tactics(refetched)).isNotEqualTo(tactics(original));
        assertThat(tactic(refetched, ALPHA_ID).name()).isEqualTo("Alpha tactic, renamed");
        assertThat(tactic(refetched, BETA_ID)).isEqualTo(BETA);
    }

    /** The same control on the descriptor: a changed level refetches changed. */
    @Test
    void aMutatedDescriptorWrittenToAFreshPackRefetchesDifferently(@TempDir Path host) throws IOException {
        PackFixtures.copyOf("pack-a", host.resolve("source"));
        FilesystemPackStore.PackRead original =
                storeOver(host.resolve("source")).read(PACK_DIRECTORY);
        PackDescriptorDso d = original.descriptor();
        PackDescriptorDso mutated = new PackDescriptorDso(
                d.packId(),
                d.packVersion(),
                d.parentPack(),
                d.name(),
                Optional.of("project"),
                d.requiresCore(),
                d.packDrg(),
                d.mutabilityPolicy(),
                d.dependencies(),
                d.overrides(),
                d.schemaVersion());

        FilesystemPackStore.PackRead refetched =
                roundTrip(withTactics(mutated, List.of(), List.of()), host.resolve("fresh"));

        assertThat(refetched.descriptor()).isNotEqualTo(original.descriptor());
        assertThat(refetched.descriptor().packLevel()).contains("project");
    }

    /** FR-012: an `overrides` edge survives a write to a fresh directory, its artifact and member intact. */
    @Test
    void aDescriptorWithAnOverridesEdgeRefetchesEqualToTheOriginal(@TempDir Path host) throws IOException {
        PackFixtures.copyOf("pack-a", host.resolve("source"));
        FilesystemPackStore.PackRead original =
                storeOver(host.resolve("source")).read(PACK_DIRECTORY);
        PackDescriptorDso d = original.descriptor();
        PackDescriptorDso settling = new PackDescriptorDso(
                d.packId(),
                d.packVersion(),
                d.parentPack(),
                d.name(),
                d.packLevel(),
                d.requiresCore(),
                d.packDrg(),
                d.mutabilityPolicy(),
                d.dependencies(),
                List.of(new PackOverride("directive:DIRECTIVE_009", "01M4P01D5TWB5FKZGNNQG3943S")),
                d.schemaVersion());

        FilesystemPackStore.PackRead refetched =
                roundTrip(withTactics(settling, List.of(), List.of()), host.resolve("fresh"));

        assertThat(refetched.descriptor()).isEqualTo(settling);
        assertThat(refetched.descriptor().overrides())
                .containsExactly(new PackOverride("directive:DIRECTIVE_009", "01M4P01D5TWB5FKZGNNQG3943S"));
    }

    /**
     * No exception any more (ADR-0036 decision 3): a {@code pack.yaml} with an undeclared key is refused on read, so a
     * value is never dropped on write-back. The clean fixture, read by the same store, is the control.
     */
    @Test
    void anUndeclaredDescriptorKeyMakesThePackUnreadable(@TempDir Path host) throws IOException {
        Path pack = PackFixtures.copyOf("pack-undeclared", host);
        PackFixtures.copyOf("pack-a", host.resolve("clean"));
        PackDirectory directory = PackDirectory.of(pack);

        assertThat(storeOver(host.resolve("clean")).read(PACK_DIRECTORY).descriptor())
                .isEqualTo(PACK_A_DESCRIPTOR);
        assertThatThrownBy(() -> storeOver(host).read(directory))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.PACK_UNREADABLE))
                .hasMessage("pack.yaml of " + directory.name() + ": unknown key 'experimental_note'");
    }

    /** Partial tolerance: the broken file is reported, and the valid elements are still returned (the control). */
    @Test
    void aBrokenTacticIsReportedWhileTheValidElementsAreStillReturned(@TempDir Path host) throws IOException {
        PackFixtures.copyOf("pack-a", host);

        FilesystemPackStore.PackRead read = storeOver(host).read(PACK_DIRECTORY);

        assertThat(tactics(read)).extracting(TacticDso::id).containsExactly(ALPHA_ID, BETA_ID);
        assertThat(read.violations()).singleElement().satisfies(violation -> {
            assertThat(violation.file()).isEqualTo(BROKEN_FILE);
            assertThat(violation.kind().value()).isEqualTo("artifact_schema_error");
        });
        assertThat(Files.exists(host.resolve("pack-a").resolve(ALPHA_FILE))).isTrue();
        assertThat(Files.exists(host.resolve("pack-a").resolve(BETA_FILE))).isTrue();
    }
}
