package lt.escape.labyrinth.server.engine;

/**
 * MEMENTO: narrow interface. One saved moment of the whole game, as
 * everyone except GameWorld sees it: something to keep and hand back,
 * with nothing to read. The state itself lives in GameWorld's private
 * Snapshot class (the wide interface), so no other class can get at it.
 */
public interface GameMemento {
}
