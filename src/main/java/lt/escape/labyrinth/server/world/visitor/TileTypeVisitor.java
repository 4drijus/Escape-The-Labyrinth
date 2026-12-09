package lt.escape.labyrinth.server.world.visitor;

import lt.escape.labyrinth.server.world.BlackPuddle;
import lt.escape.labyrinth.server.world.BluePuddle;
import lt.escape.labyrinth.server.world.Bush;
import lt.escape.labyrinth.server.world.RedPuddle;
import lt.escape.labyrinth.server.world.Wall;
import lt.escape.labyrinth.shared.TileType;

/**
 * VISITOR #2 -- which TileType the client should draw for a tile.
 *
 * Replaces the instanceof chain StateMirror used to have. If a new tile
 * class is added, the compiler forces a new visit method here instead of
 * the chain silently falling through at runtime.
 */
public final class TileTypeVisitor implements TileVisitor<TileType> {

    /** Holds no state, so one instance is enough. */
    public static final TileTypeVisitor INSTANCE = new TileTypeVisitor();

    private TileTypeVisitor() {
    }

    @Override
    public TileType visitBluePuddle(BluePuddle puddle) {
        return TileType.BLUE_PUDDLE;
    }

    @Override
    public TileType visitRedPuddle(RedPuddle puddle) {
        return TileType.RED_PUDDLE;
    }

    @Override
    public TileType visitBlackPuddle(BlackPuddle puddle) {
        return TileType.BLACK_PUDDLE;
    }

    @Override
    public TileType visitBush(Bush bush) {
        return TileType.BUSH;
    }

    /** Walls are sent to the client separately (WALLS:), never as tiles. */
    @Override
    public TileType visitWall(Wall wall) {
        throw new IllegalArgumentException("Walls are not sent as tiles");
    }
}
