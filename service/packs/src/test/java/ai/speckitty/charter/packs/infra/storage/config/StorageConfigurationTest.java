package ai.speckitty.charter.packs.infra.storage.config;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.packs.infra.storage.ConfigRoot;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The operator's line at start that says where the packs are read from (J11). */
class StorageConfigurationTest {

    @TempDir
    Path temp;

    @Test
    void theLineNamesThePackDomainAndHowToMoveTheRoot() throws IOException {
        Files.createDirectories(temp.resolve("packs"));

        assertThat(StorageConfiguration.whereThePacksAre(new ConfigRoot(temp)))
                .isEqualTo("Packs are read from " + temp.resolve("packs") + "/<pack>/ (charter.config-root " + temp
                        + ", set with --configRootLocation=<dir> or CHARTER_CONFIGROOT).");
    }

    @Test
    void aMissingPackDomainIsNamedWithWhatToDo() {
        assertThat(StorageConfiguration.whereThePacksAre(new ConfigRoot(temp)))
                .endsWith(" It does not exist yet, so no pack is served: copy each pack directory into it, or register"
                        + " packs with registration on (charter.registration.enabled=true).");
    }
}
