package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.packs.application.WholePackWriteStore;
import ai.speckitty.charter.packs.domain.ConfiguredPack;
import ai.speckitty.charter.packs.domain.MutabilityPolicySource;
import ai.speckitty.charter.packs.domain.Pack;
import ai.speckitty.charter.packs.domain.PackCompositionFacts;
import ai.speckitty.charter.packs.domain.facets.FacetsDocument;
import ai.speckitty.charter.packs.examples.ExamplePacks;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * One read per surface call (#554, S1, T028, NFR-004): a {@link ReadCounters} meter around each call counts the
 * walks of the tree and the store's whole reads, and sees one walk and one read of the staged tree per
 * registration load, the census, the validate facts and the assembly input all from that walk, and the composition
 * facts built from that read without reading again. The second read the registration made through
 * {@code contentsOf} and a single-pack {@link DomainRepositoryService} is gone.
 */
@DisplayName("one read of a pack per surface call (#554, T028)")
class OneReadTest {

    private static final YamlSerializationStrategy STRATEGY = new YamlSerializationStrategy();

    @Test
    @DisplayName("a registration's load reads the staged tree once, its composition facts included")
    void theRegistrationLoadReadsOnce(@TempDir Path host) {
        Path pack = ExamplePacks.copyOf(ExamplePacks.ORG, host);
        ReadCounters.Measured<WholePackWriteStore.Contents> load =
                ReadCounters.measured(() -> StagedReads.contents(new WholePackStore(STRATEGY), pack));

        assertThat(load.read().walks()).as("one walk of the staged tree").isOne();
        assertThat(load.read().runs()).as("one run of the store half").isOne();
        assertThat(load.read().reads()).isOne();
        assertThat(load.value().facts().held()).isNotEmpty();
    }

    @Test
    @DisplayName("the rest of a registration's staged steps read nothing again: the strip and the stamp work from the"
            + " one read (FR-016)")
    void theStripAndTheStampReadNothing(@TempDir Path host) {
        Path pack = ExamplePacks.copyOf(ExamplePacks.ORG, host);
        WholePackStore store = new WholePackStore(STRATEGY);
        ai.speckitty.charter.packs.application.PackRegistrationService.ReadUpload read = StagedReads.read(store, pack);
        ReadCounters steps = ReadCounters.during(() -> {
            store.removeNotHeld(
                    new ai.speckitty.charter.packs.application.StagedPack(pack),
                    read.read().notHeld());
            store.stampManifest(new ai.speckitty.charter.packs.application.StagedPack(pack), read.read());
        });

        assertThat(steps).isEqualTo(new ReadCounters(0, 0, 0));
        assertThat(ReadCounters.during(() -> StagedReads.read(store, pack)).walks())
                .as("the positive control on the same pack: a read is counted")
                .isOne();
        assertThat(pack.resolve(PackFileSet.MANIFEST)).exists();
    }

    @Test
    @DisplayName("a stored pack's load walks and reads it once, its composition facts included")
    void theStoredLoadReadsOnce(@TempDir Path host) {
        Path pack = ExamplePacks.copyOf(ExamplePacks.BUILT_IN, host);
        ReadCounters load = ReadCounters.during(
                () -> new WholePackStore(STRATEGY).loadStored(new PackIdentifier(ExamplePacks.BUILT_IN), pack));

        assertThat(load.walks()).isOne();
        assertThat(load.reads()).isOne();
    }

    @Test
    @DisplayName("the composing read walks and reads the pack once, through the one reader's StoreRead half")
    void theComposingReadReadsOnce(@TempDir Path host) {
        Path pack = ExamplePacks.copyOf(ExamplePacks.BUILT_IN, host);
        DomainRepositoryService service = new DomainRepositoryService(
                () -> List.of(new PackLocation(ExamplePacks.BUILT_IN, ExamplePacks.level(ExamplePacks.BUILT_IN), pack)),
                STRATEGY);
        ReadCounters.Measured<PackCompositionFacts> facts =
                ReadCounters.measured(() -> service.compositionFacts(new PackIdentifier(ExamplePacks.BUILT_IN)));

        assertThat(facts.read().walks()).isOne();
        assertThat(facts.read().reads()).isOne();
        assertThat(facts.read().runs())
                .as("the composing read runs the one reader's StoreRead half (operator decision 2026-11-17)")
                .isOne();
        assertThat(facts.value().held()).isNotEmpty();
    }

    @Test
    @DisplayName("the pack under resolution walks and reads the pack once, through the one reader's StoreRead half")
    void thePackUnderResolutionReadsOnce(@TempDir Path host) {
        Path pack = ExamplePacks.copyOf(ExamplePacks.BUILT_IN, host);
        ConfiguredPack configured = new ConfiguredPack(
                new PackIdentifier(ExamplePacks.BUILT_IN), ExamplePacks.level(ExamplePacks.BUILT_IN));
        ReadCounters read =
                ReadCounters.during(() -> CompositionFactsBuilder.underResolution(configured, pack, STRATEGY));

        assertThat(read).isEqualTo(new ReadCounters(1, 1, 1));
    }

    @Test
    @DisplayName("the one reader walks the tree once: the validate facts, the census and the assembly input share it")
    void theOneReaderWalksOnce(@TempDir Path host) {
        Path pack = ExamplePacks.copyOf(ExamplePacks.BUILT_IN, host);
        ReadCounters read = ReadCounters.during(() -> new FileSystemPackInspector()
                .readTree(new ai.speckitty.charter.packs.domain.PackRoot(
                        "built-in", java.util.Optional.empty(), pack.toString())));

        assertThat(read.walks()).isOne();
        assertThat(read.reads()).isOne();
    }

    @Test
    @DisplayName("the composition facts are built from a read already made, and read nothing")
    void theFactsBuilderReadsNothing(@TempDir Path host) {
        Path pack = ExamplePacks.copyOf(ExamplePacks.BUILT_IN, host);
        FilesystemPackStore store = new FilesystemPackStore(pack.getParent(), STRATEGY);
        PackIdentifier key = new PackIdentifier(ExamplePacks.BUILT_IN);
        FilesystemPackStore.GraphRead graphs = store.readGraphs(PackDirectory.of(pack));
        FilesystemPackStore.PackRead read = store.read(PackDirectory.of(pack), graphs);
        Pack assembled = StoreRead.assembly(key, read, new HashMap<>(), graphs, new ArrayList<>())
                .build();
        ReadCounters built = ReadCounters.during(() -> CompositionFactsBuilder.build(
                assembled, read, graphs.documents(), MutabilityPolicySource.empty(), FacetsDocument.EMPTY));

        assertThat(built).isEqualTo(new ReadCounters(0, 0, 0));
        assertThat(ReadCounters.during(() -> store.read(PackDirectory.of(pack), graphs))
                        .reads())
                .as("the positive control on the same store: a whole read is counted")
                .isOne();
    }
}
