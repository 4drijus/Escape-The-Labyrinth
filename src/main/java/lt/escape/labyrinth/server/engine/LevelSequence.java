package lt.escape.labyrinth.server.engine;

import lt.escape.labyrinth.server.level.Level;
import lt.escape.labyrinth.server.level.menu.LevelLockedException;
import lt.escape.labyrinth.server.level.menu.LevelMenu;

/**
 * SUBSYSTEM: which level comes next. Walks through the level menu's
 * entries. It only sees the ILevelEntry interface (Proxy pattern), so it
 * does not know whether a level is built lazily and checked for access
 * (LevelEntryProxy) or was built up front (RealLevelEntry).
 * After the last level it wraps to the first.
 */
final class LevelSequence {

    private final LevelMenu menu;
    private int index = 0;

    LevelSequence(LevelMenu menu) {
        this.menu = menu;
    }

    LevelMenu menu() {
        return menu;
    }

    /** The template of the level the sequence currently points at. */
    Level current() {
        return menu.entry(number()).getLevel();
    }

    boolean isLast() {
        return index == menu.size() - 1;
    }

    /** Marks the current level completed (unlocking the next), moves on (wrapping after the last) and returns it. */
    Level advance() {
        menu.markCompleted(number());
        index = (index + 1) % menu.size();
        return current();
    }

    /**
     * Moves to the given 1-based level -- from the level menu or when a
     * checkpoint from another level is loaded.
     *
     * @throws LevelLockedException if the level is locked; the sequence then stays where it was
     */
    Level jumpTo(int number) {
        Level level = menu.entry(number).getLevel(); // may throw before anything changes
        index = number - 1;
        return level;
    }

    /** 1-based, for messages. */
    int number() {
        return index + 1;
    }
}
