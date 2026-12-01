package lt.escape.labyrinth.server.level.menu;

import lt.escape.labyrinth.server.level.Level;

/**
 * PROXY pattern -- Subject.
 *
 * One entry (row) of the level menu. The menu, LevelSequence and GameWorld
 * only ever talk to this interface, so they cannot tell whether they hold
 * the real level ({@link RealLevelEntry}) or its stand-in
 * ({@link LevelEntryProxy}). That is what lets the implementation be swapped
 * with a single line (see {@link LevelMenu#create}).
 */
public interface ILevelEntry {

    /** 1-based position in the menu. */
    int getNumber();

    String getName();

    String getDifficulty();

    /** Can the players open this level right now? */
    boolean isUnlocked();

    /** Has the (expensive) Level object already been built? */
    boolean isLoaded();

    /**
     * The level template. GameWorld never plays it directly -- it always
     * plays a {@code copy()} -- so the same object can be handed out again.
     *
     * @throws LevelLockedException if the level may not be opened yet
     */
    Level getLevel();
}
