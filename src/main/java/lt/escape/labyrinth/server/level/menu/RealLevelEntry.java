package lt.escape.labyrinth.server.level.menu;

import lt.escape.labyrinth.server.level.Level;
import lt.escape.labyrinth.server.level.LevelDirector;

/**
 * PROXY pattern -- RealSubject.
 *
 * The real thing: the constructor immediately asks the Director to build the
 * whole Level (walls, tiles, enemies, door, switches, exit ...). That is the
 * expensive part the proxy postpones. A RealLevelEntry has no access rules:
 * every level is always open.
 */
public final class RealLevelEntry implements ILevelEntry {

    private static final LevelDirector DIRECTOR = new LevelDirector();

    private final LevelDescriptor descriptor;
    private final Level level;

    public RealLevelEntry(LevelDescriptor descriptor) {
        this.descriptor = descriptor;
        this.level = DIRECTOR.construct(descriptor.builder()); // eager, expensive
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
        return true;
    }

    @Override
    public boolean isLoaded() {
        return true;
    }

    @Override
    public Level getLevel() {
        return level;
    }
}
