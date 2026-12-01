package lt.escape.labyrinth.server.level.menu;

import lt.escape.labyrinth.server.level.ILevelBuilder;

/**
 * The cheap part of a menu entry: what the menu shows (number, name,
 * difficulty) plus the builder that knows how to make the expensive part.
 * Building the Level itself is left to RealLevelEntry.
 */
public record LevelDescriptor(int number, String name, String difficulty, ILevelBuilder builder) {

    public LevelDescriptor {
        if (number < 1) {
            throw new IllegalArgumentException("Level numbers start at 1");
        }
        if (builder == null) {
            throw new IllegalArgumentException("A level needs a builder");
        }
    }
}
