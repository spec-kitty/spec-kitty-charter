package ai.speckitty.charter.packs.infra.storage.config;

import ai.speckitty.charter.kernel.config.StartupRefusal;
import ai.speckitty.charter.packs.domain.PackReading;
import ai.speckitty.charter.packs.domain.ProfileEnhancementGateway;
import ai.speckitty.charter.packs.infra.storage.AgentProfileEnhancements;
import ai.speckitty.charter.packs.infra.storage.ConfigRoot;
import ai.speckitty.charter.packs.infra.storage.ConfigRootLock;
import ai.speckitty.charter.packs.infra.storage.DomainRepositoryService;
import ai.speckitty.charter.packs.infra.storage.FileSystemPackInspector;
import ai.speckitty.charter.packs.infra.storage.Locations;
import ai.speckitty.charter.packs.infra.storage.SerializationStrategy;
import ai.speckitty.charter.packs.infra.storage.StorageRootLocations;
import ai.speckitty.charter.packs.infra.storage.YamlSerializationStrategy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.LazyInitializationExcludeFilter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.source.ConfigurationPropertyName;
import org.springframework.boot.context.properties.source.ConfigurationPropertySource;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.context.properties.source.IterableConfigurationPropertySource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * The persistence edge's configuration: it scans the storage package for its stereotyped beans, registers the plain
 * {@link DomainRepositoryService} as the single bean realizing the pack ports, and supplies the format that service is
 * built with, the {@link ConfigRoot} ({@code charter.config-root}) and the packs it reads and writes there. A
 * database-backed sibling would swap the {@link SerializationStrategy} bean, not the service.
 *
 * <p>A test replaces the root with a {@code @Primary} {@link ConfigRoot} of its own (the deployable's
 * {@code ConfigRootTestConfiguration}); the pack locations follow it. The writer lock is the one bean that creates a
 * directory: the root itself, when it does not exist yet and the container profile is not active (#729).
 */
@Configuration(proxyBeanMethods = false)
@ComponentScan("ai.speckitty.charter.packs.infra.storage")
@EnableConfigurationProperties(StorageProperties.class)
public class StorageConfiguration {

    private static final Logger LOG = LoggerFactory.getLogger(StorageConfiguration.class);

    /**
     * The container profile (ADR-0041), under which the root must already exist; the deployable's
     * {@code ContainerProperties.PROFILE} is this constant.
     */
    public static final String CONTAINER_PROFILE = "container";

    /** The properties the configuration root replaced; a stale one fails the start rather than serving nothing. */
    private static final List<ConfigurationPropertyName> RETIRED =
            List.of(ConfigurationPropertyName.of("charter.packs"), ConfigurationPropertyName.of("charter.storage"));

    /** For Spring, which instantiates the configuration class. */
    public StorageConfiguration() {}

    /**
     * The serialization format of pack files.
     *
     * @return the YAML strategy
     */
    @Bean
    SerializationStrategy serializationStrategy() {
        return new YamlSerializationStrategy();
    }

    /**
     * The edge concretization of the pack persistence ports, registered here rather than by a stereotype, so the class
     * stays free of Spring: the production round trip builds it too, and pack-doctor runs that without Spring (#478).
     *
     * @param locations the configured pack locations
     * @param strategy the serialization format
     * @return the service realizing every pack port
     */
    @Bean
    DomainRepositoryService domainRepositoryService(Locations locations, SerializationStrategy strategy) {
        return new DomainRepositoryService(locations, strategy);
    }

    /**
     * The one reader of a pack tree (#554, S1, S6): the domain port a registration reads a staged tree through, so the
     * application ring names no storage type and no onion rule is widened.
     *
     * @param strategy the serialization format the store reads, which the reader reads in too
     * @return the file-system reader
     */
    @Bean
    PackReading packReading(SerializationStrategy strategy) {
        return new FileSystemPackInspector(strategy);
    }

    /**
     * The profile enhancement merge and the inheritance along {@code specializes_from} (rulings D5 to D7), which the
     * effective profile read composes through.
     *
     * @return the merge over the agent profiles the store binds
     */
    @Bean
    ProfileEnhancementGateway profileEnhancements() {
        return AgentProfileEnhancements.INSTANCE;
    }

    /**
     * The configured root, made absolute against the working directory at startup.
     *
     * @param properties the bound configuration
     * @return the configuration root
     * @throws StartupRefusal when {@code charter.config-root} is empty, or names something that exists and is
     *     not a directory; the message names the property, not the path
     */
    @Bean
    @ConditionalOnProperty("charter.config-root")
    ConfigRoot configRoot(StorageProperties properties) {
        Path root = properties.configRoot();
        if (root == null || root.toString().isBlank()) {
            throw new StartupRefusal("charter.config-root is configured but empty; name a directory");
        }
        if (Files.exists(root) && !Files.isDirectory(root)) {
            throw new StartupRefusal("charter.config-root must name a directory; it names something else that exists");
        }
        return new ConfigRoot(root);
    }

    /**
     * The one writer of the configuration root (#349): held from startup until the context closes, so a second service
     * process started on the same root refuses to start; the contexts of one process share it. A root that does not
     * exist yet is created to be locked (#729), except under the container profile, whose root must already be the
     * mounted volume (ADR-0041). Without a configured root there is nothing to guard.
     *
     * @param root the configuration root, the {@code @Primary} one when a test supplies its own
     * @param environment the environment, read for the container profile
     * @return the lock; one that holds nothing when no root is configured, or the root cannot be created or
     *     written
     * @throws StartupRefusal when another charter service holds the root
     */
    @Bean(destroyMethod = "close")
    ConfigRootLock configRootLock(ObjectProvider<ConfigRoot> root, Environment environment) {
        ConfigRoot configured = root.getIfAvailable();
        if (configured == null) {
            return ConfigRootLock.none();
        }
        return environment.matchesProfiles(CONTAINER_PROFILE)
                ? ConfigRootLock.acquireExisting(configured)
                : ConfigRootLock.acquire(configured);
    }

    /**
     * Keeps the writer lock eager when {@code spring.main.lazy-initialization} is set, so no setting can start a second
     * writer.
     *
     * @return the filter that excludes the lock from lazy initialization
     */
    @Bean
    static LazyInitializationExcludeFilter configRootLockIsEager() {
        return LazyInitializationExcludeFilter.forBeanTypes(ConfigRootLock.class);
    }

    /**
     * The packs the store reads and writes: every directory under {@code <config-root>/packs}. Without a configured
     * root the service serves no packs.
     *
     * @param root the configuration root, the {@code @Primary} one when a test supplies its own
     * @param environment where a retired property would be found
     * @return the packs of the pack domain
     * @throws StartupRefusal when a retired property ({@code charter.packs}, {@code charter.storage.*}) is set
     */
    @Bean
    Locations storageLocations(ObjectProvider<ConfigRoot> root, Environment environment) {
        rejectRetired(environment);
        ConfigRoot configured = root.getIfAvailable();
        if (configured == null) {
            LOG.info("No configuration root (charter.config-root) is set: the service serves no packs.");
            return List::of;
        }
        LOG.info(whereThePacksAre(configured));
        return new StorageRootLocations(configured.packs());
    }

    /**
     * The operator's line at start (J11): where the packs are read from, and, when that directory does not exist yet,
     * that no pack is served and how to provide one.
     *
     * @param root the configuration root
     * @return the line
     */
    static String whereThePacksAre(ConfigRoot root) {
        String where = "Packs are read from " + root.packs() + "/<pack>/ (charter.config-root " + root.root()
                + ", set with --configRootLocation=<dir> or CHARTER_CONFIGROOT).";
        return Files.isDirectory(root.packs())
                ? where
                : where + " It does not exist yet, so no pack is served: copy each pack directory into it, or register"
                        + " packs with registration on (charter.registration.enabled=true).";
    }

    private static void rejectRetired(Environment environment) {
        for (ConfigurationPropertySource source : ConfigurationPropertySources.get(environment)) {
            if (source instanceof IterableConfigurationPropertySource iterable) {
                iterable.stream()
                        .filter(name -> RETIRED.stream()
                                .anyMatch(retired -> retired.equals(name) || retired.isAncestorOf(name)))
                        .findFirst()
                        .ifPresent(name -> {
                            throw new StartupRefusal(Objects.toString(name)
                                    + " is no longer read: packs live under charter.config-root (<root>/packs/<pack>);"
                                    + " pass --configRootLocation <path>");
                        });
            }
        }
    }
}
