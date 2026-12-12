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
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.jspecify.annotations.Nullable;

/**
 * The one writer process of a configuration root (#349): an exclusive lock on {@value #FILE} in the root, held while the
 * service runs, so a second service process started on the same root refuses to start rather than silently losing an
 * acknowledged write of the first. Every service that opens a root takes it, including one that registers nothing,
 * since a read can repair an interrupted commit and so writes too (ADR-0061).
 *
 * <p>The guard is between processes. Inside one process the pack write locks are already shared by every application
 * context ({@code PackWriteLocks} is JVM-wide), so the contexts of one process over one root share one lock, released
 * when the last of them closes.
 *
 * <p>This detects a second writer; it does not make several writers safe (#233). The lock is the operating system's
 * advisory file lock: it is released when the process ends, however it ends, so a crashed service leaves nothing to
 * clean up. Nothing here creates a directory: a root that does not exist yet holds nothing to lose, and is not locked
 * until a service starts on it once it exists. A root the service cannot write to has no writer to guard: no lock is
 * taken, and that is logged.
 */
public final class ConfigRootLock implements AutoCloseable {

    /** The lock file, in the configuration root. */
    public static final String FILE = ".charter-service.lock";

    private static final Log LOGGER = LogFactory.getLog(ConfigRootLock.class);

    /** The locks this process holds, by root, with the number of contexts holding each. */
    private static final Map<Path, Held> HELD = new HashMap<>();

    private final @Nullable Path root;

    private boolean closed;

    private ConfigRootLock(@Nullable Path root) {
        this.root = root;
    }

    /**
     * The lock of no root: a service without a configuration root writes no files.
     *
     * @return a lock that holds nothing
     */
    public static ConfigRootLock none() {
        return new ConfigRootLock(null);
    }

    /**
     * Takes the lock of a configuration root, or shares the one this process already holds.
     *
     * @param configRoot the configuration root
     * @return the lock, to close when the service stops; it holds nothing for a root that does not exist or cannot be
     *     written
     * @throws StartupRefusal when another process holds the root's lock
     */
    public static ConfigRootLock acquire(ConfigRoot configRoot) {
        Path directory = Objects.requireNonNull(configRoot, "configRoot").root();
        if (!Files.isDirectory(directory)) {
            LOGGER.info("charter.config-root does not exist yet, so no writer lock is taken until the next start");
            return none();
        }
        synchronized (HELD) {
            Held held = HELD.get(directory);
            if (held != null) {
                held.count++;
                return new ConfigRootLock(directory);
            }
            FileChannel channel;
            try {
                channel =
                        FileChannel.open(directory.resolve(FILE), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            } catch (IOException | UnsupportedOperationException | SecurityException e) {
                LOGGER.info("charter.config-root cannot be written, so no writer lock is taken: " + e.getMessage());
                return none();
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
            HELD.put(directory, new Held(channel, lock));
            return new ConfigRootLock(directory);
        }
    }

    /**
     * Whether this process holds the root's lock through this handle: false for no root, for a root that did not
     * exist or could not be written, and once closed.
     *
     * @return whether the lock is held
     */
    public boolean held() {
        if (root == null || closed) {
            return false;
        }
        synchronized (HELD) {
            Held held = HELD.get(root);
            return held != null && held.lock.isValid();
        }
    }

    /** Releases this handle; the lock itself is released when the last handle of the process closes. */
    @Override
    public void close() {
        if (root == null) {
            return;
        }
        synchronized (HELD) {
            if (closed) {
                return;
            }
            closed = true;
            Held held = HELD.get(root);
            if (held != null && --held.count == 0) {
                HELD.remove(root);
                closeQuietly(held.channel);
            }
        }
    }

    private static void closeQuietly(FileChannel channel) {
        try {
            channel.close();
        } catch (IOException e) {
            LOGGER.warn("The writer lock of charter.config-root could not be released cleanly: " + e.getMessage());
        }
    }

    /** A lock this process holds, and how many open handles share it. */
    private static final class Held {

        private final FileChannel channel;

        private final FileLock lock;

        private int count = 1;

        Held(FileChannel channel, FileLock lock) {
            this.channel = channel;
            this.lock = lock;
        }
    }
}
