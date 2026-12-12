package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.packs.application.ClosureQueries;
import ai.speckitty.charter.packs.application.ClosureView;
import ai.speckitty.charter.packs.application.ConsistentRead;
import ai.speckitty.charter.packs.application.OfferingReadService;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The deployed closure queries remember a verified compose by its digest (J5), over real pack files and the real
 * digest: an unchanged pack is answered without composing again, and a changed pack is never answered stale; it
 * composes afresh and answers the new content.
 */
class ClosureComposeMemoTest {

    @TempDir
    Path root;

    private Path pack;

    /** How often the compose asked the store for its packs: a remembered answer asks nothing. */
    private final AtomicInteger composeReads = new AtomicInteger();

    private ClosureQueries queries;

    @BeforeEach
    void wire() throws IOException, URISyntaxException {
        pack = root.resolve("pack-a");
        Path fixture = Path.of(ClosureComposeMemoTest.class
                .getResource("/roundtrip-fixtures/pack-a")
                .toURI());
        Files.createDirectories(pack);
        try (Stream<Path> files = Files.list(fixture)) {
            for (Path file : files.toList()) {
                // The fixture's broken tactic is for the read tests; a closure composes only valid packs.
                if (!file.getFileName().toString().startsWith("broken-")) {
                    Files.copy(file, pack.resolve(file.getFileName().toString()));
                }
            }
        }
        List<PackLocation> locations = List.of(new PackLocation("pack-a", PackLevel.ORG, pack));
        // The compose reads through a store whose locations count; the catalog and the digest read their own.
        DomainRepositoryService store = new DomainRepositoryService(
                () -> {
                    composeReads.incrementAndGet();
                    return locations;
                },
                new YamlSerializationStrategy());
        DomainRepositoryService catalog = new DomainRepositoryService(() -> locations, new YamlSerializationStrategy());
        ConsistentRead read = new ConsistentRead(new FileSystemPackSources(() -> locations));
        OfferingReadService offering = new OfferingReadService(store, store, store, read);
        queries = new ClosureQueries(offering, catalog, read, store, store, AgentProfileEnhancements.INSTANCE);
    }

    private ClosureView snapshot() {
        return queries.snapshot(Optional.empty());
    }

    @Test
    void anUnchangedPackIsAnsweredFromTheRememberedCompose() {
        ClosureView first = snapshot();
        int composed = composeReads.get();

        ClosureView again = snapshot();

        assertThat(composed).as("the first read composes").isPositive();
        assertThat(composeReads.get()).as("the second read composes nothing").isEqualTo(composed);
        assertThat(again.fingerprint()).isEqualTo(first.fingerprint());
        assertThat(again.closureFingerprint()).isEqualTo(first.closureFingerprint());
        assertThat(again.heldIds()).isEqualTo(first.heldIds());
    }

    @Test
    void anAddedArtifactIsComposedAfreshAndHeld() throws IOException {
        ClosureView before = snapshot();
        assertThat(before.heldIds().getOrDefault(ArtifactKind.TACTIC, Set.of())).doesNotContain("gamma-tactic");
        int composed = composeReads.get();

        Files.writeString(
                pack.resolve("gamma-tactic.tactic.yaml"),
                Files.readString(pack.resolve("alpha-tactic.tactic.yaml"), StandardCharsets.UTF_8)
                        .replace("id: alpha-tactic", "id: gamma-tactic")
                        .replace("name: Alpha tactic", "name: Gamma tactic"),
                StandardCharsets.UTF_8);
        ClosureView after = snapshot();

        assertThat(composeReads.get()).as("a changed pack composes again").isGreaterThan(composed);
        assertThat(after.fingerprint()).isNotEqualTo(before.fingerprint());
        assertThat(after.heldIds().get(ArtifactKind.TACTIC)).contains("gamma-tactic", "alpha-tactic");
    }

    @Test
    void anEditedFileIsComposedAfreshAndAnEditBackIsAnsweredAsBefore() throws IOException {
        Path alpha = pack.resolve("alpha-tactic.tactic.yaml");
        String original = Files.readString(alpha, StandardCharsets.UTF_8);
        ClosureView before = snapshot();
        int composed = composeReads.get();

        Files.writeString(alpha, original.replace("id: alpha-tactic", "id: delta-tactic"), StandardCharsets.UTF_8);
        ClosureView edited = snapshot();

        assertThat(composeReads.get()).as("an edited file composes again").isGreaterThan(composed);
        assertThat(edited.fingerprint()).isNotEqualTo(before.fingerprint());
        assertThat(edited.heldIds().get(ArtifactKind.TACTIC))
                .contains("delta-tactic")
                .doesNotContain("alpha-tactic");

        Files.writeString(alpha, original, StandardCharsets.UTF_8);
        ClosureView restored = snapshot();

        assertThat(restored.fingerprint()).isEqualTo(before.fingerprint());
        assertThat(restored.heldIds()).isEqualTo(before.heldIds());
    }
}
