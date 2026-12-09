package lt.escape.labyrinth.server.level.menu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The level menu: an ordered list of {@link ILevelEntry} plus the players'
 * {@link LevelProgress}. It is the Proxy pattern's client -- it only knows
 * the ILevelEntry interface.
 *
 * Which implementation sits behind the interface is chosen in one place,
 * {@link #create}. Switching {@link Mode} swaps the implementation without
 * touching anything else (useful during the defense).
 */
public final class LevelMenu {

    public enum Mode {
        /** Every entry is a LevelEntryProxy: lazy, locked until earned, with statistics. */
        PROXY,
        /** Every entry is a RealLevelEntry: all levels built up front, all open. */
        REAL
    }

    private final Mode mode;
    private final LevelProgress progress;
    private final List<ILevelEntry> entries;

    private LevelMenu(Mode mode, LevelProgress progress, List<ILevelEntry> entries) {
        this.mode = mode;
        this.progress = progress;
        this.entries = Collections.unmodifiableList(entries);
    }

    public static LevelMenu create(Mode mode, List<LevelDescriptor> descriptors) {
        return create(mode, descriptors, true);
    }

    /** @param verbose false silences the proxies' log lines (benchmark) */
    public static LevelMenu create(Mode mode, List<LevelDescriptor> descriptors, boolean verbose) {
        if (descriptors.isEmpty()) {
            throw new IllegalArgumentException("Need at least one level");
        }
        LevelProgress progress = new LevelProgress();
        List<ILevelEntry> entries = new ArrayList<>(descriptors.size());
        for (LevelDescriptor descriptor : descriptors) {
            entries.add(mode == Mode.PROXY
                    ? new LevelEntryProxy(descriptor, progress, verbose)
                    : new RealLevelEntry(descriptor));
        }
        return new LevelMenu(mode, progress, entries);
    }

    public Mode getMode() {
        return mode;
    }

    public List<ILevelEntry> getEntries() {
        return entries;
    }

    public int size() {
        return entries.size();
    }

    /** 1-based. */
    public ILevelEntry entry(int number) {
        if (number < 1 || number > entries.size()) {
            throw new IllegalArgumentException("No level " + number + " in the menu");
        }
        return entries.get(number - 1);
    }

    public LevelProgress getProgress() {
        return progress;
    }

    /** Finishing a level unlocks the next one. */
    public void markCompleted(int number) {
        progress.markCompleted(number);
    }
}
