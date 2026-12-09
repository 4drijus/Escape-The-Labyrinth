package lt.escape.labyrinth.server.level.menu;

/** Thrown by LevelEntryProxy when a level is opened before it has been unlocked. */
public class LevelLockedException extends RuntimeException {

    private final int levelNumber;

    public LevelLockedException(int levelNumber, String message) {
        super(message);
        this.levelNumber = levelNumber;
    }

    public int getLevelNumber() {
        return levelNumber;
    }
}
