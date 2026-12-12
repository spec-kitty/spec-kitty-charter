package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.kernel.config.StartupRefusal;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * One writer per configuration root (#349): a second service on a root another one holds refuses to start, in this
 * process and in another, and the root is free again once the holder stops.
 */
class ConfigRootLockTest {

    @Test
    void aSecondLockOnTheSameRootIsRefusedNamingTheSetting(@TempDir Path root) {
        try (ConfigRootLock first = ConfigRootLock.acquire(new ConfigRoot(root))) {
            assertThat(first.held()).isTrue();
            assertThatThrownBy(() -> ConfigRootLock.acquire(new ConfigRoot(root)))
                    .isInstanceOf(StartupRefusal.class)
                    .hasMessageContaining("charter.config-root is in use by another charter service");
        }
    }

    @Test
    void theRootIsFreeAgainOnceTheHolderCloses(@TempDir Path root) {
        ConfigRootLock.acquire(new ConfigRoot(root)).close();

        try (ConfigRootLock again = ConfigRootLock.acquire(new ConfigRoot(root))) {
            assertThat(again.held()).isTrue();
        }
    }

    @Test
    void aRootThatDoesNotExistYetIsCreatedToHoldTheLock(@TempDir Path parent) {
        Path root = parent.resolve("not-yet");

        try (ConfigRootLock lock = ConfigRootLock.acquire(new ConfigRoot(root))) {
            assertThat(lock.held()).isTrue();
            assertThat(root.resolve(ConfigRootLock.FILE)).exists();
            assertThat(root.resolve(ConfigRoot.PACKS)).as("only the root is created").doesNotExist();
        }
    }

    @Test
    void differentRootsDoNotContend(@TempDir Path parent) {
        try (ConfigRootLock a = ConfigRootLock.acquire(new ConfigRoot(parent.resolve("a")));
                ConfigRootLock b = ConfigRootLock.acquire(new ConfigRoot(parent.resolve("b")))) {
            assertThat(a.held()).isTrue();
            assertThat(b.held()).isTrue();
        }
    }

    @Test
    void noRootHoldsNothing() {
        try (ConfigRootLock none = ConfigRootLock.none()) {
            assertThat(none.held()).isFalse();
        }
    }

    @Test
    void aLockHeldByAnotherProcessRefusesTheStart(@TempDir Path root) throws IOException, InterruptedException {
        Path file = Files.createDirectories(root).resolve(ConfigRootLock.FILE);
        Path holder = Files.writeString(root.resolve("Holder.java"), """
                import java.nio.channels.FileChannel;
                import java.nio.file.*;
                public class Holder {
                    public static void main(String[] a) throws Exception {
                        try (FileChannel c = FileChannel.open(Path.of(a[0]), StandardOpenOption.CREATE,
                                StandardOpenOption.WRITE); var l = c.lock()) {
                            System.out.println("held");
                            System.out.flush();
                            System.in.read();
                        }
                    }
                }
                """);
        Path java = Path.of(System.getProperty("java.home"), "bin", "java");
        Process process = new ProcessBuilder(List.of(java.toString(), holder.toString(), file.toString()))
                .redirectErrorStream(true)
                .start();
        try {
            assertThat(new String(process.getInputStream().readNBytes(4), StandardCharsets.UTF_8)).isEqualTo("held");

            assertThatThrownBy(() -> ConfigRootLock.acquire(new ConfigRoot(root)))
                    .isInstanceOf(StartupRefusal.class);
        } finally {
            process.getOutputStream().close();
            process.waitFor(30, TimeUnit.SECONDS);
            process.destroyForcibly();
        }
        try (ConfigRootLock after = ConfigRootLock.acquire(new ConfigRoot(root))) {
            assertThat(after.held()).as("free once the other process ends").isTrue();
        }
    }
}
