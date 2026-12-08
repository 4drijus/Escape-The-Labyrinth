package lt.escape.labyrinth.server;

import lt.escape.labyrinth.server.engine.GameMemento;
import lt.escape.labyrinth.server.engine.GameWorld;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * MEMENTO: Caretaker. Keeps the game's mementos by name, for the console's
 * "snapshot <name>" and "restore <name>". It never looks inside one --
 * only GameWorld can.
 *
 * Both run on the game loop, and the reply goes out once the work is
 * actually done, so a script waiting for it carries on from the saved /
 * restored game.
 */
public final class Snapshots {

    private final GameWorld world;
    private final Map<String, GameMemento> saved = new ConcurrentHashMap<>();

    public Snapshots(GameWorld world) {
        this.world = world;
    }

    public void save(String name, Consumer<String> reply) {
        world.runOnGameLoop(() -> {
            saved.put(name, world.createMemento());
            reply.accept("snapshot " + name + " saved");
        });
    }

    public void restore(String name, Consumer<String> reply) {
        world.runOnGameLoop(() -> {
            GameMemento memento = saved.get(name);
            if (memento == null) {
                reply.accept("restore " + name + " failed: no snapshot called '" + name + "'");
                return;
            }
            world.restore(memento);
            reply.accept("restore " + name + " done");
        });
    }
}
