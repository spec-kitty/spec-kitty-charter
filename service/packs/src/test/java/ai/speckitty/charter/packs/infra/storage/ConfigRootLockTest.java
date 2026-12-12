package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import ai.speckitty.charter.kernel.config.StartupRefusal;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * One writer process per configuration root (#349): a service in another process on a root this one holds refuses to
 * start, the contexts of one process share the lock, and the root is free again once its last holder stops.
 */
class ConfigRootLockTest {

    @Test
    void aLockHeldByAnotherProcessRefusesTheStartNamingTheSetting(@TempDir Path root)
            throws IOException, InterruptedException {
        Path file = root.resolve(ConfigRootLock.FILE);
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
        ProcessBuilder builder = new ProcessBuilder(List.of(java.toString(), holder.toString(), file.toString()))
                .redirectErrorStream(true);
        builder.environment().remove("JAVA_TOOL_OPTIONS");
        Process process = builder.start();
        try {
            BufferedReader out =
                    new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
            String line;
            do {
                line = out.readLine();
            } while (line != null && !line.equals("held"));
            assertThat(line).as("the other process holds the lock").isEqualTo("held");

            assertThatThrownBy(() -> ConfigRootLock.acquire(new ConfigRoot(root)))
                    .isInstanceOf(StartupRefusal.class)
                    .hasMessageContaining("charter.config-root is in use by another charter service");
        } finally {
            process.getOutputStream().close();
            process.waitFor(30, TimeUnit.SECONDS);
            process.destroyForcibly();
        }
        try (ConfigRootLock after = ConfigRootLock.acquire(new ConfigRoot(root))) {
            assertThat(after.held()).as("free once the other process ends").isTrue();
        }
    }

    @Test
    void theContextsOfOneProcessShareTheLockUntilTheLastCloses(@TempDir Path root) throws IOException {
        ConfigRootLock first = ConfigRootLock.acquire(new ConfigRoot(root));
        ConfigRootLock second = ConfigRootLock.acquire(new ConfigRoot(root));
        assertThat(first.held()).isTrue();
        assertThat(second.held()).isTrue();

        first.close();
        first.close();
        assertThat(first.held()).isFalse();
        assertThat(second.held()).as("still held by the other context").isTrue();

        second.close();
        try (var channel = java.nio.channels.FileChannel.open(
                        root.resolve(ConfigRootLock.FILE), java.nio.file.StandardOpenOption.WRITE);
                var lock = channel.tryLock()) {
            assertThat(lock).as("released once the last context closes").isNotNull();
        }
    }

    @Test
    void twoSpellingsOfOneRootShareOneLockAndNeitherReleasesIt(@TempDir Path parent) throws IOException {
        Path root = Files.createDirectories(parent.resolve("root"));
        Path link = Files.createSymbolicLink(parent.resolve("link"), root);

        try (ConfigRootLock first = ConfigRootLock.acquire(new ConfigRoot(root))) {
            try (ConfigRootLock second = ConfigRootLock.acquire(new ConfigRoot(link))) {
                assertThat(second.held()).as("the link names the same root").isTrue();
            }
            assertThat(first.held())
                    .as("closing the other spelling keeps the lock")
                    .isTrue();
        }
    }

    @Test
    void aWritableRootWhoseLockFileCannotBeOpenedRefusesTheStart(@TempDir Path root) throws IOException {
        Path file = Files.createFile(root.resolve(ConfigRootLock.FILE));
        Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("r--r--r--"));
        assumeFalse(Files.isWritable(file), "the user running the test writes any file");

        assertThatThrownBy(() -> ConfigRootLock.acquire(new ConfigRoot(root)))
                .isInstanceOf(StartupRefusal.class)
                .hasMessageContaining("cannot be opened for writing");
    }

    @Test
    void aRootThatDoesNotExistYetIsCreatedAndLocked(@TempDir Path parent) throws IOException {
        Path root = parent.resolve("not-yet").resolve("root");

        try (ConfigRootLock lock = ConfigRootLock.acquire(new ConfigRoot(root))) {
            assertThat(lock.held())
                    .as("a fresh root is guarded from the start (#729)")
                    .isTrue();
            assertThat(root).isDirectory();
            try (var entries = Files.list(root)) {
                assertThat(entries.map(Path::getFileName).map(Path::toString))
                        .as("only the root is created, not a domain directory")
                        .containsExactly(ConfigRootLock.FILE);
            }
        }
    }

    @Test
    void aRootThatMustExistIsNeitherCreatedNorLocked(@TempDir Path parent) {
        Path root = parent.resolve("unmounted");

        try (ConfigRootLock lock = ConfigRootLock.acquireExisting(new ConfigRoot(root))) {
            assertThat(lock.held()).isFalse();
            assertThat(root).doesNotExist();
        }
    }

    @Test
    void aRootThatMustExistAndDoesIsLocked(@TempDir Path root) {
        try (ConfigRootLock lock = ConfigRootLock.acquireExisting(new ConfigRoot(root))) {
            assertThat(lock.held()).isTrue();
        }
    }

    @Test
    void aRootThatCannotBeCreatedHoldsNothing(@TempDir Path parent) throws IOException {
        // A parent that is a file refuses the directory for any user, root included.
        Path file = Files.writeString(parent.resolve("a-file"), "x");
        Path root = file.resolve("root");

        try (ConfigRootLock lock = ConfigRootLock.acquire(new ConfigRoot(root))) {
            assertThat(lock.held()).isFalse();
            assertThat(root).doesNotExist();
        }
    }

    @Test
    void differentRootsDoNotContend(@TempDir Path parent) throws IOException {
        Path a = Files.createDirectories(parent.resolve("a"));
        Path b = Files.createDirectories(parent.resolve("b"));
        try (ConfigRootLock lockA = ConfigRootLock.acquire(new ConfigRoot(a));
                ConfigRootLock lockB = ConfigRootLock.acquire(new ConfigRoot(b))) {
            assertThat(lockA.held()).isTrue();
            assertThat(lockB.held()).isTrue();
        }
    }

    @Test
    void noRootHoldsNothing() {
        try (ConfigRootLock none = ConfigRootLock.none()) {
            assertThat(none.held()).isFalse();
        }
    }
}
