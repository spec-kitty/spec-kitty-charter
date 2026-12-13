package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.packs.application.ClosureQueries;
import ai.speckitty.charter.packs.application.ClosureView;
import ai.speckitty.charter.packs.application.ConsistentRead;
import ai.speckitty.charter.packs.application.OfferingReadService;
import ai.speckitty.charter.packs.domain.PackSources;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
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

    /** The configured packs; a test may configure another one without a file the digest covers. */
    private final AtomicReference<List<PackLocation>> locations = new AtomicReference<>();

    /** A change to make once, right after the next whole-source digest. */
    private final AtomicReference<Runnable> afterDigest = new AtomicReference<>();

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
        locations.set(List.of(new PackLocation("pack-a", PackLevel.ORG, pack)));
        // The compose reads through a store whose locations count; the catalog and the digest read their own.
        DomainRepositoryService store = new DomainRepositoryService(
                () -> {
                    composeReads.incrementAndGet();
                    return locations.get();
                },
                new YamlSerializationStrategy());
        DomainRepositoryService catalog = new DomainRepositoryService(locations::get, new YamlSerializationStrategy());
        FileSystemPackSources files = new FileSystemPackSources(locations::get);
        // The digest the reads verify at; a test may change a file right after one digest is taken.
        PackSources sources = new PackSources() {
            @Override
            public String fingerprint() {
                String digest = files.fingerprint();
                Runnable change = afterDigest.getAndSet(null);
                if (change != null) {
                    change.run();
                }
                return digest;
            }

            @Override
            public String fingerprintOf(Collection<String> packNames) {
                return files.fingerprintOf(packNames);
            }
        };
        ConsistentRead read = new ConsistentRead(sources);
        OfferingReadService offering = new OfferingReadService(store, store, store, read);
        queries = ClosureQueries.remembering(
                offering, catalog, read, store, store, AgentProfileEnhancements.INSTANCE, store);
    }

    private ClosureView snapshot() {
        return queries.snapshot(List.of(new PackIdentifier("pack-a")));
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

    @Test
    void aReadThatWentStaleRemembersNothingUnderTheDigestItStartedAt() throws IOException {
        Path alpha = pack.resolve("alpha-tactic.tactic.yaml");
        String original = Files.readString(alpha, StandardCharsets.UTF_8);
        // The first digest names the original file; the compose then reads an edited one, so the read is stale and
        // retried. Nothing the stale read composed may be answered for the original digest.
        afterDigest.set(() -> write(alpha, original.replace("id: alpha-tactic", "id: delta-tactic")));
        ClosureView edited = snapshot();
        assertThat(edited.heldIds().get(ArtifactKind.TACTIC)).contains("delta-tactic");

        write(alpha, original);
        int composed = composeReads.get();
        ClosureView restored = snapshot();

        assertThat(composeReads.get())
                .as("the original digest was never remembered")
                .isGreaterThan(composed);
        assertThat(restored.heldIds().get(ArtifactKind.TACTIC))
                .contains("alpha-tactic")
                .doesNotContain("delta-tactic");
    }

    @Test
    void aReadRootedAtOtherPacksIsRememberedApart() throws IOException {
        Path other = root.resolve("pack-b");
        Files.createDirectories(other);
        try (Stream<Path> files = Files.list(pack)) {
            for (Path file : files.toList()) {
                Files.copy(file, other.resolve(file.getFileName().toString()));
            }
        }
        Path descriptor = other.resolve("pack.yaml");
        write(
                descriptor,
                Files.readString(descriptor, StandardCharsets.UTF_8)
                        .replace("01M5DEH8R0VNDTR1PF1XTVRE0A", "01M5DEH8R0VNDTR1PF1XTVRE0B")
                        .replace("name: roundtrip-a", "name: roundtrip-b"));
        locations.set(List.of(
                new PackLocation("pack-a", PackLevel.ORG, pack), new PackLocation("pack-b", PackLevel.ORG, other)));
        List<PackIdentifier> rooted = List.of(new PackIdentifier("pack-b"));
        ClosureView fromA = snapshot();
        int composed = composeReads.get();

        ClosureView first = queries.snapshot(rooted);
        int afterRooted = composeReads.get();
        ClosureView again = queries.snapshot(new ArrayList<>(rooted));
        ClosureView fromAAgain = snapshot();

        assertThat(afterRooted).as("other roots compose on their own").isGreaterThan(composed);
        assertThat(composeReads.get()).as("each set of roots is remembered").isEqualTo(afterRooted);
        assertThat(again.heldIds()).isEqualTo(first.heldIds());
        assertThat(fromAAgain.heldIds()).isEqualTo(fromA.heldIds());
    }

    private static void write(Path file, String content) {
        try {
            Files.writeString(file, content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
