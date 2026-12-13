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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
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
 * clean up. A root that does not exist yet is created, as the first write would create it, and locked (#729):
 * otherwise two services started on a fresh root would both run unguarded for their whole life. It is the one
 * directory a storage bean creates at startup; the domain directories are still created by the first write. Where the
 * root must already exist (the container profile, ADR-0041), {@link #acquireExisting} creates nothing. A root that
 * cannot be created, or that the service cannot write to, has no writer to guard: no lock is taken, and that is
 * logged. A root it can write to whose lock file it cannot open, or on a file system that refuses the lock, refuses
 * the start: either would otherwise leave a writer unguarded.
 */
public final class ConfigRootLock implements AutoCloseable {

    /** The lock file, in the configuration root. */
    public static final String FILE = ".charter-service.lock";

    private static final Log LOGGER = LogFactory.getLog(ConfigRootLock.class);

    /** The locks this process holds, by root, with the number of contexts holding each. */
    private static final Map<Path, Held> HELD = new HashMap<>();

    /** Channels that must stay open, as closing them would release a lock this process holds by another channel. */
    private static final List<FileChannel> PARKED = new ArrayList<>();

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
     * Takes the lock of a configuration root, or shares the one this process already holds. The root is identified by
     * its real path, so two spellings of one root (a symbolic link, {@code /var} and {@code /private/var}) share one
     * lock: a second channel on a file this process locks would release the lock when it closed.
     *
     * @param configRoot the configuration root
     * @return the lock, to close when the service stops; it holds nothing for a root that cannot be created, or one
     *     the service cannot write to
     * @throws StartupRefusal when another process holds the root's lock; when the root can be written but its lock
     *     file cannot be opened; or when the file system refuses to take the lock
     */
    public static ConfigRootLock acquire(ConfigRoot configRoot) {
        return acquire(configRoot, true);
    }

    /**
     * Takes the lock of a configuration root that must already exist, as {@link #acquire} does, but creates nothing: a
     * root that does not exist is not locked. For the container profile, whose root is a mounted volume (ADR-0041): a
     * root created here would let a start on an unmounted volume pass the check that refuses it, whatever order the
     * two run in.
     *
     * @param configRoot the configuration root
     * @return the lock, to close when the service stops; it holds nothing for a root that does not exist, or one the
     *     service cannot write to
     * @throws StartupRefusal as {@link #acquire} does
     */
    public static ConfigRootLock acquireExisting(ConfigRoot configRoot) {
        return acquire(configRoot, false);
    }

    private static ConfigRootLock acquire(ConfigRoot configRoot, boolean createMissing) {
        Path spelled = Objects.requireNonNull(configRoot, "configRoot").root();
        if (!existsOrIsCreated(spelled, createMissing)) {
            return none();
        }
        Path directory;
        try {
            directory = spelled.toRealPath();
        } catch (IOException e) {
            throw new UncheckedIOException("charter.config-root could not be resolved", e);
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
                if (Files.isWritable(directory)) {
                    throw new StartupRefusal("charter.config-root can be written, but its lock file " + FILE
                            + " cannot be opened for writing; give that file to the user the service runs as");
                }
                LOGGER.warn("charter.config-root cannot be written, so no writer lock is taken: " + e.getMessage());
                return none();
            }
            FileLock lock;
            try {
                lock = channel.tryLock();
            } catch (OverlappingFileLockException e) {
                // Another channel of this process locks the file, outside this class: closing this one would release
                // that lock, so the channel is kept open for the life of the process.
                PARKED.add(channel);
                throw new IllegalStateException(
                        "The lock file of charter.config-root is already locked in this process", e);
            } catch (IOException e) {
                closeQuietly(channel);
                throw new StartupRefusal("the file system of charter.config-root refuses the lock on " + FILE + " ("
                        + e.getMessage() + "); give the service a root on a file system that supports file locks");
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
     * Whether the root is a directory, creating it first when it is missing and may be created (#729).
     *
     * @param root the root as configured
     * @param createMissing whether a missing root is created
     * @return whether the root is a directory now; false, logged, when it is missing and not created
     */
    private static boolean existsOrIsCreated(Path root, boolean createMissing) {
        if (Files.isDirectory(root)) {
            return true;
        }
        if (!createMissing) {
            LOGGER.info("charter.config-root does not exist, so no writer lock is taken");
            return false;
        }
        try {
            // As the first write creates it: the domain directories inside take the same default permissions.
            Files.createDirectories(root);
        } catch (IOException | UnsupportedOperationException | SecurityException e) {
            LOGGER.warn(
                    "charter.config-root does not exist and cannot be created, so no writer lock is taken and the root"
                            + " is unguarded until the service restarts: " + e.getMessage());
            return false;
        }
        LOGGER.info("charter.config-root did not exist, so it is created to take the writer lock");
        return true;
    }

    /**
     * Whether this process holds the root's lock through this handle: false for no root, for a root that did not
     * exist or could not be written, and once closed.
     *
     * @return whether the lock is held
     */
    public boolean held() {
        if (root == null) {
            return false;
        }
        synchronized (HELD) {
            Held held = HELD.get(root);
            return !closed && held != null && held.lock.isValid();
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
