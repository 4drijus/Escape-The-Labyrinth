package lt.escape.labyrinth.server.engine;

import lt.escape.labyrinth.server.Checkpoint;

/**
 * MEMENTO: one saved moment of the whole game -- which level, the level as
 * it was, both players and the bullets in flight.
 *
 * Only GameWorld (the Originator, same package) can look inside. Whoever
 * keeps mementos (the Caretaker, see Snapshots) just stores them and hands
 * them back. The saved state itself is a Checkpoint, made with Prototype.
 */
public final class GameMemento {

    private final Checkpoint state;

    GameMemento(Checkpoint state) {
        this.state = state;
    }

    Checkpoint state() {
        return state;
    }
}
