package lt.escape.labyrinth.server.level.menu;

/**
 * Which levels the players have earned. Level 1 is always open; finishing
 * level N opens level N + 1. The proxies consult this before handing out
 * a level (the "security" part of the Proxy pattern).
 */
public final class LevelProgress {

    private int highestUnlocked = 1;

    public boolean isUnlocked(int levelNumber) {
        return levelNumber >= 1 && levelNumber <= highestUnlocked;
    }

    public void markCompleted(int levelNumber) {
        highestUnlocked = Math.max(highestUnlocked, levelNumber + 1);
    }

    /** For demos and benchmarks: open everything up to the given level. */
    public void unlockUpTo(int levelNumber) {
        highestUnlocked = Math.max(highestUnlocked, levelNumber);
    }

    public int getHighestUnlocked() {
        return highestUnlocked;
    }
}
