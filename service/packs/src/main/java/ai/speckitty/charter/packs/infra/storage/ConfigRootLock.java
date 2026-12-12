package ai.speckitty.charter.packs.infra.storage;

import ai.speckitty.charter.kernel.config.StartupRefusal;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Objects;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.jspecify.annotations.Nullable;

/**
 * The one writer of a configuration root (#349): an exclusive lock on {@value #FILE} in the root, held while the service
 * runs, so a second service started on the same root refuses to start rather than silently losing an acknowledged write
 * of the first. Every service that opens a root takes it, including one that registers nothing, since a read can repair
 * an interrupted commit and so writes too (ADR-0061).
 *
 * <p>This detects a second writer; it does not make several writers safe (#233). The lock is the operating system's
 * advisory file lock: it is released when the process ends, however it ends, so a crashed service leaves nothing to
 * clean up. A root that does not exist yet is created, as the first write would create it. A root the service cannot
 * write to has no writer to guard: no lock is taken, and that is logged.
 */
public final class ConfigRootLock implements AutoCloseable {

    /** The lock file, in the configuration root. */
    public static final String FILE = ".charter-service.lock";

    private static final Log LOGGER = LogFactory.getLog(ConfigRootLock.class);

    private final @Nullable FileChannel channel;

    private final @Nullable FileLock lock;

    private ConfigRootLock(@Nullable FileChannel channel, @Nullable FileLock lock) {
        this.channel = channel;
        this.lock = lock;
    }

    /**
     * The lock of no root: a service without a configuration root writes no files.
     *
     * @return a lock that holds nothing
     */
    public static ConfigRootLock none() {
        return new ConfigRootLock(null, null);
    }

    /**
     * Takes the lock of a configuration root.
     *
     * @param root the configuration root
     * @return the held lock, to close when the service stops
     * @throws StartupRefusal when another service holds the root's lock
     */
    public static ConfigRootLock acquire(ConfigRoot root) {
        Objects.requireNonNull(root, "root");
        Path directory = root.root();
        Path file = directory.resolve(FILE);
        FileChannel channel;
        try {
            Files.createDirectories(directory);
            channel = FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        } catch (IOException | UnsupportedOperationException | SecurityException e) {
            LOGGER.info("charter.config-root cannot be written, so no writer lock is taken: " + e.getMessage());
            return new ConfigRootLock(null, null);
        }
        FileLock lock;
        try {
            lock = channel.tryLock();
        } catch (OverlappingFileLockException e) {
            lock = null;
        } catch (IOException e) {
            closeQuietly(channel);
            throw new UncheckedIOException("The writer lock of charter.config-root could not be taken", e);
        }
        if (lock == null) {
            closeQuietly(channel);
            throw new StartupRefusal("charter.config-root is in use by another charter service (its lock file "
                    + FILE + " is held); stop that service, or give this one a configuration root of its own");
        }
        return new ConfigRootLock(channel, lock);
    }

    /**
     * Whether the lock is held: false for no root, or for a root the service cannot write to.
     *
     * @return whether this service holds the root's lock
     */
    public boolean held() {
        return lock != null && lock.isValid();
    }

    /** Releases the lock, when the service stops. */
    @Override
    public void close() {
        if (channel != null) {
            closeQuietly(channel);
        }
    }

    private static void closeQuietly(FileChannel channel) {
        try {
            channel.close();
        } catch (IOException e) {
            LOGGER.warn("The writer lock of charter.config-root could not be released cleanly: " + e.getMessage());
        }
    }
}
