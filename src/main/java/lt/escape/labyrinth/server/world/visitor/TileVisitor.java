package lt.escape.labyrinth.server.world.visitor;

import lt.escape.labyrinth.server.world.BlackPuddle;
import lt.escape.labyrinth.server.world.BluePuddle;
import lt.escape.labyrinth.server.world.Bush;
import lt.escape.labyrinth.server.world.RedPuddle;
import lt.escape.labyrinth.server.world.Wall;

/**
 * VISITOR pattern -- Visitor.
 *
 * One visit method per concrete Tile. A new operation on tiles is a new
 * class implementing this interface; the tile classes themselves do not
 * change. Each tile's accept() calls the matching visit method (double
 * dispatch), so no visitor needs an instanceof chain.
 *
 * @param <R> what the operation returns (Void when it only has an effect)
 */
public interface TileVisitor<R> {

    R visitBluePuddle(BluePuddle puddle);

    R visitRedPuddle(RedPuddle puddle);

    R visitBlackPuddle(BlackPuddle puddle);

    R visitBush(Bush bush);

    R visitWall(Wall wall);
}
