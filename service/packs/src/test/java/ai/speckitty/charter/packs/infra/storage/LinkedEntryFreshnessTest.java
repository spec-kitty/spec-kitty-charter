package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.packs.application.CompositionFactsCache;
import ai.speckitty.charter.packs.application.PackRevision;
import ai.speckitty.charter.packs.application.PackRevisions;
import ai.speckitty.charter.packs.application.PackWriteGeneration;
import ai.speckitty.charter.packs.application.RegistryWriteLock;
import ai.speckitty.charter.packs.domain.PackCompositionFacts;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A link that appears in a pack after a read was kept is never answered from what was kept (#734): the per-pack
 * digest the facts cache is valid for names the pack's links, so the next read reads the store again, and the store
 * refuses the pack that holds the link (D6).
 */
class LinkedEntryFreshnessTest {

    private static final PackIdentifier PACK = new PackIdentifier("pack-a");

    @TempDir
    Path root;

    private Path pack;
    private DomainRepositoryService store;
    private CompositionFactsCache cache;
    private final AtomicInteger loads = new AtomicInteger();

    @BeforeEach
    void wire() throws IOException, URISyntaxException {
        pack = Files.createDirectories(root.resolve("pack-a"));
        Path fixture = Path.of(LinkedEntryFreshnessTest.class
                .getResource("/roundtrip-fixtures/pack-a")
                .toURI());
        try (Stream<Path> files = Files.list(fixture)) {
            for (Path file : files.toList()) {
                // The fixture's broken tactic is for the read tests; this pack must read whole.
                if (!file.getFileName().toString().startsWith("broken-")) {
                    Files.copy(file, pack.resolve(file.getFileName().toString()));
                }
            }
        }
        List<PackLocation> locations = List.of(new PackLocation("pack-a", PackLevel.ORG, pack));
        store = new DomainRepositoryService(() -> locations, new YamlSerializationStrategy());
        PackRevisions revisions = new PackRevisions() {
            @Override
            public PackRevision currentRevision(PackIdentifier id) {
                throw new UnsupportedOperationException("the cache reads the digest alone");
            }

            @Override
            public String digestOf(PackIdentifier id) {
                return FileSystemPackSources.digestOfPack(pack, id.value());
            }
        };
        cache = new CompositionFactsCache(
                revisions, new PackWriteGeneration(), new RegistryWriteLock(Duration.ofMillis(200)), 8);
    }

    private PackCompositionFacts facts() {
        return cache.facts(PACK, id -> {
            loads.incrementAndGet();
            return store.compositionFacts(id);
        });
    }

    @Test
    void aLinkThatAppearsAfterAKeptReadIsReadAgainAndRefused() throws IOException {
        facts();
        facts();
        assertThat(loads.get()).as("the unchanged pack is kept").isEqualTo(1);

        Files.createSymbolicLink(pack.resolve("gamma-tactic.tactic.yaml"), pack.resolve("alpha-tactic.tactic.yaml"));

        assertThatThrownBy(this::facts)
                .isInstanceOf(CharterRefusal.class)
                .hasMessageContaining("gamma-tactic.tactic.yaml");
        assertThat(loads.get())
                .as("the link moved the digest, so the store was read again")
                .isEqualTo(2);
    }
}
