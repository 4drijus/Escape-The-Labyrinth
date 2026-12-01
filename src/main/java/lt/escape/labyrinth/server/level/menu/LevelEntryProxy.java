package lt.escape.labyrinth.server.level.menu;

import lt.escape.labyrinth.server.level.Level;

import java.util.Locale;

/**
 * PROXY pattern -- Proxy.
 *
 * Stands in for a {@link RealLevelEntry} and implements the same
 * {@link ILevelEntry} interface, so the menu cannot tell the two apart.
 * It adds three things in front of the real object:
 *
 * <ol>
 *   <li><b>Delayed creation (virtual proxy)</b> -- the RealLevelEntry, and
 *       with it the whole Level, is only built the first time someone
 *       actually opens the level. Opening the menu costs nothing; levels
 *       that are never played are never built.</li>
 *   <li><b>Security (protection proxy)</b> -- a level that has not been
 *       unlocked yet (see {@link LevelProgress}) is refused with a
 *       {@link LevelLockedException}. The check runs on the server, so a
 *       modified client cannot skip levels.</li>
 *   <li><b>Added functionality</b> -- the proxy caches the built level and
 *       keeps statistics (how often it was opened, refused, and how long
 *       building took) without RealLevelEntry knowing about any of it.</li>
 * </ol>
 *
 * The cheap data (number, name, difficulty) is answered by the proxy itself,
 * without creating the real object.
 */
public final class LevelEntryProxy implements ILevelEntry {

    private final LevelDescriptor descriptor;
    private final LevelProgress progress;
    private final boolean verbose;

    private RealLevelEntry real; // null until the level is first opened

    // ---- added functionality: statistics ----
    private int openCount;
    private int deniedCount;
    private long buildNanos = -1;

    public LevelEntryProxy(LevelDescriptor descriptor, LevelProgress progress) {
        this(descriptor, progress, true);
    }

    /** @param verbose false keeps the benchmark output clean */
    public LevelEntryProxy(LevelDescriptor descriptor, LevelProgress progress, boolean verbose) {
        this.descriptor = descriptor;
        this.progress = progress;
        this.verbose = verbose;
    }

    @Override
    public int getNumber() {
        return descriptor.number();
    }

    @Override
    public String getName() {
        return descriptor.name();
    }

    @Override
    public String getDifficulty() {
        return descriptor.difficulty();
    }

    @Override
    public boolean isUnlocked() {
        return progress.isUnlocked(descriptor.number());
    }

    @Override
    public boolean isLoaded() {
        return real != null;
    }

    @Override
    public Level getLevel() {
        // 1. Security: refuse levels that are still locked.
        if (!isUnlocked()) {
            deniedCount++;
            log("ACCESS DENIED to level %d (%s) -- finish level %d first",
                    getNumber(), getName(), progress.getHighestUnlocked());
            throw new LevelLockedException(getNumber(),
                    "Level " + getNumber() + " (" + getName() + ") is locked. Finish level "
                            + progress.getHighestUnlocked() + " first.");
        }

        // 2. Delayed creation: build the real level only now, and only once.
        if (real == null) {
            long start = System.nanoTime();
            real = new RealLevelEntry(descriptor);
            buildNanos = System.nanoTime() - start;
            log("Level %d (%s) built on first use in %.3f ms",
                    getNumber(), getName(), buildNanos / 1_000_000.0);
        }

        // 3. Added functionality: statistics, then delegate.
        openCount++;
        return real.getLevel();
    }

    public int getOpenCount() {
        return openCount;
    }

    public int getDeniedCount() {
        return deniedCount;
    }

    /** -1 while the level has not been built. */
    public long getBuildNanos() {
        return buildNanos;
    }

    private void log(String format, Object... args) {
        if (verbose) {
            System.out.println("[LevelProxy] " + String.format(Locale.ROOT, format, args));
        }
    }
}
