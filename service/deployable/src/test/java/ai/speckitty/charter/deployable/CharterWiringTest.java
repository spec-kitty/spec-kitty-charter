package ai.speckitty.charter.deployable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.kernel.config.StartupRefusal;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.packs.application.ServiceInfoQuery;
import ai.speckitty.charter.packs.infra.storage.ConfigRoot;
import ai.speckitty.charter.packs.infra.storage.ConfigRootLock;
import ai.speckitty.charter.packs.infra.storage.Locations;
import ai.speckitty.charter.packs.infra.storage.PackLocation;
import ai.speckitty.charter.packs.infra.storage.config.StorageConfiguration;
import ai.speckitty.charter.packvalidation.PackCheck;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.LazyInitializationBeanFactoryPostProcessor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/** How {@link CharterWiring} takes its pack locations from the storage layer's {@code charter.config-root}. */
class CharterWiringTest {

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(CharterProperties.class)
    @Import({CharterWiring.class, StorageConfiguration.class})
    static class Wiring {}

    private final ApplicationContextRunner runner = new ApplicationContextRunner().withUserConfiguration(Wiring.class);

    private static void pack(Path root, String name, String level) throws IOException {
        Path dir = Files.createDirectories(root.resolve(ConfigRoot.PACKS).resolve(name));
        Files.writeString(
                dir.resolve("pack.yaml"),
                "pack_id: " + name + "\npack_version: 1.0.0\nname: " + name + "\npack_level: " + level + "\n");
    }

    @Test
    void eachPackOfThePackDomainIsALocationAtItsDeclaredLevel(@TempDir Path root) throws IOException {
        pack(root, "qa", "org");
        pack(root, "built-in", "built-in");
        pack(root, "my-project", "project");

        runner.withPropertyValues("charter.config-root=" + root)
                .run(context -> assertThat(context.getBean(CharterWiring.PackLocations.class)
                                .get())
                        .containsExactly(
                                new PackLocation("built-in", PackLevel.BUILT_IN, root.resolve("packs/built-in")),
                                new PackLocation("my-project", PackLevel.PROJECT, root.resolve("packs/my-project")),
                                new PackLocation("qa", PackLevel.ORG, root.resolve("packs/qa"))));
    }

    @Test
    void theReadPathAndTheStoreShareOneSourceOfLocations(@TempDir Path root) throws IOException {
        pack(root, "qa", "org");

        runner.withPropertyValues("charter.config-root=" + root).run(context -> {
            List<PackLocation> before =
                    context.getBean(CharterWiring.PackLocations.class).get();
            pack(root, "audit", "org");
            assertThat(context.getBean(CharterWiring.PackLocations.class).get())
                    .hasSize(before.size() + 1)
                    .isEqualTo(context.getBean(Locations.class).all());
        });
    }

    @Test
    void theServiceHoldsItsRootsWriterLockUntilItStopsEvenUnderLazyInitialization(@TempDir Path root)
            throws IOException {
        // The beans are never fetched while running: getBean would create a lazy lock and hide a skipped one.
        runner.withBean(LazyInitializationBeanFactoryPostProcessor.class)
                .withPropertyValues("charter.config-root=" + root)
                .run(context -> {
                    try (FileChannel channel = FileChannel.open(
                            root.resolve(ConfigRootLock.FILE), StandardOpenOption.CREATE, StandardOpenOption.WRITE)) {
                        assertThatThrownBy(channel::tryLock)
                                .as("the lock is held from startup, not when something first asks for it")
                                .isInstanceOf(OverlappingFileLockException.class);
                    }
                });
        try (FileChannel channel = FileChannel.open(root.resolve(ConfigRootLock.FILE), StandardOpenOption.WRITE);
                FileLock lock = channel.tryLock()) {
            assertThat(lock).as("released when the service stops").isNotNull();
        }
    }

    @Test
    void aRelativeRootIsFixedAgainstTheWorkingDirectory() {
        // Under build/, which is ignored: the writer lock creates the root it names (#729).
        String relative = "build/charter-wiring-test/relative/root";
        runner.withPropertyValues("charter.config-root=" + relative)
                .run(context -> assertThat(context.getBean(ConfigRoot.class).root())
                        .isEqualTo(Path.of(relative).toAbsolutePath().normalize()));
    }

    @Test
    void aRootThatDoesNotExistYetServesNoPacksAndOnlyTheRootIsCreatedToBeLocked(@TempDir Path directory) {
        Path missing = directory.resolve("not-yet");

        runner.withPropertyValues("charter.config-root=" + missing).run(context -> {
            assertThat(context.getBean(CharterWiring.PackLocations.class).get()).isEmpty();
            assertThat(context.getBean(ConfigRootLock.class).held())
                    .as("a fresh root is locked from the start (#729)")
                    .isTrue();
            try (var entries = Files.list(missing)) {
                assertThat(entries.map(Path::getFileName).map(Path::toString))
                        .as("the lock creates the root and nothing else; no domain directory is created")
                        .containsExactly(ConfigRootLock.FILE);
            }
        });
    }

    @Test
    void underTheContainerProfileARootThatDoesNotExistIsNeitherCreatedNorLocked(@TempDir Path directory) {
        Path missing = directory.resolve("unmounted");

        // Whatever order the beans start in, the lock must not create the volume the container check requires.
        runner.withPropertyValues(
                        "charter.config-root=" + missing, "spring.profiles.active=" + ContainerProperties.PROFILE)
                .run(context -> {
                    assertThat(context.getBean(ConfigRootLock.class).held()).isFalse();
                    assertThat(missing).doesNotExist();
                });
    }

    @Test
    void aRootThatIsAFileOrEmptyFailsTheStartNamingTheProperty(@TempDir Path directory) throws IOException {
        Path file = Files.writeString(directory.resolve("a-file"), "x");

        for (String configured : List.of(file.toString(), "")) {
            runner.withPropertyValues("charter.config-root=" + configured)
                    .run(context -> assertThat(context)
                            .hasFailed()
                            .getFailure()
                            .rootCause()
                            .isInstanceOf(StartupRefusal.class)
                            .hasMessageContaining("charter.config-root")
                            .hasMessageNotContaining(file.toString()));
        }
    }

    @Test
    void noConfiguredRootMeansNoPacks() {
        runner.run(context -> assertThat(
                        context.getBean(CharterWiring.PackLocations.class).get())
                .isEmpty());
    }

    @Test
    void aRetiredPackPropertyFailsTheStartInsteadOfServingNothing(@TempDir Path root) {
        for (String retired : List.of("charter.packs[0].path=/packs/qa", "charter.storage.root=/packs")) {
            runner.withPropertyValues("charter.config-root=" + root, retired)
                    .run(context -> assertThat(context)
                            .hasFailed()
                            .getFailure()
                            .rootCause()
                            .isInstanceOf(StartupRefusal.class)
                            .hasMessageContaining("no longer read")
                            .hasMessageContaining("--configRootLocation"));
        }
    }

    @Test
    void theWorktreeIdIsTheConfiguredOneOrAStableIdDerivedFromTheConfigRoot(@TempDir Path root) throws IOException {
        runner.withPropertyValues("charter.worktree-id=wt-7")
                .run(context -> assertThat(
                                context.getBean(ServiceInfoQuery.class).worktree())
                        .isEqualTo("wt-7"));
        String derived = CharterWiring.derivedWorktreeId(new ConfigRoot(Path.of("/srv/charter")));
        assertThat(derived).matches("[0-9a-f]{16}").doesNotContain("srv");
        assertThat(CharterWiring.derivedWorktreeId(new ConfigRoot(Path.of("/srv/charter"))))
                .isEqualTo(derived);
        assertThat(CharterWiring.derivedWorktreeId(new ConfigRoot(Path.of("/srv/other"))))
                .isNotEqualTo(derived);

        pack(root, "qa", "org");
        String before = CharterWiring.derivedWorktreeId(new ConfigRoot(root));
        pack(root, "audit", "org");
        assertThat(CharterWiring.derivedWorktreeId(new ConfigRoot(root)))
                .as("adding a pack does not change the id")
                .isEqualTo(before);
        runner.withPropertyValues("charter.config-root=" + root)
                .run(context -> assertThat(
                                context.getBean(ServiceInfoQuery.class).worktree())
                        .isEqualTo(before));
    }

    @Test
    void aConfiguredProjectConfigurationDirectoryIsTheLocationAndNoneMeansNoLocation(@TempDir Path directory) {
        runner.withPropertyValues("charter.project-config-dir=" + directory)
                .run(context -> assertThat(context.getBean(CharterWiring.ProjectConfigLocation.class)
                                .get())
                        .contains(directory));
        runner.run(context -> assertThat(context.getBean(CharterWiring.ProjectConfigLocation.class)
                        .get())
                .isEmpty());
    }

    @Test
    void aProjectConfigurationDirectoryThatIsNotThereFailsTheStartNamingTheProperty(@TempDir Path directory)
            throws IOException {
        Path missing = directory.resolve("no-such-dir");
        Path file = Files.writeString(directory.resolve("a-file"), "x");

        for (Path configured : List.of(missing, file)) {
            runner.withPropertyValues("charter.project-config-dir=" + configured)
                    .run(context -> assertThat(context)
                            .hasFailed()
                            .getFailure()
                            .rootCause()
                            .isInstanceOf(StartupRefusal.class)
                            .hasMessageContaining("charter.project-config-dir")
                            .hasMessageNotContaining(configured.toString()));
        }
    }

    @Test
    void theServiceInfoFingerprintFollowsTheConfiguredDirectory(@TempDir Path directory) throws IOException {
        Files.writeString(directory.resolve("config.yaml"), "a");
        runner.withPropertyValues("charter.project-config-dir=" + directory).run(context -> {
            ServiceInfoQuery query = context.getBean(ServiceInfoQuery.class);
            String before = query.answer().sourceFingerprint();
            Files.writeString(directory.resolve("config.yaml"), "b");
            assertThat(query.answer().sourceFingerprint()).isNotEqualTo(before);
        });
    }

    @Test
    void validateModeIsNoBeanOfTheService() {
        // C-003 (#554): validate mode is pack-validation's PackCheck, which deployable keeps on its test
        // classpath only; the service runs no pack-validation main code, so no bean carries it.
        runner.run(
                context -> assertThat(context.getBeansOfType(PackCheck.class)).isEmpty());
    }
}
