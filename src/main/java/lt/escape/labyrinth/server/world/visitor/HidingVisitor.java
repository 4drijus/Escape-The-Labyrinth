package lt.escape.labyrinth.server.world.visitor;

import lt.escape.labyrinth.server.world.BlackPuddle;
import lt.escape.labyrinth.server.world.BluePuddle;
import lt.escape.labyrinth.server.world.Bush;
import lt.escape.labyrinth.server.world.RedPuddle;
import lt.escape.labyrinth.server.world.Tile;
import lt.escape.labyrinth.server.world.Wall;
import lt.escape.labyrinth.shared.Player;

import java.util.List;

/**
 * VISITOR #3 -- does this tile hide the player from enemies?
 *
 * Only a bush the player is standing in hides them. EnemySystem leaves
 * hidden players out of the list turrets aim at and chasers follow, so a
 * player in a bush is not shot at. (Bullets already in the air still hit.)
 */
public final class HidingVisitor implements TileVisitor<Boolean> {

    private final Player player;

    public HidingVisitor(Player player) {
        this.player = player;
    }

    /** True if any of the tiles hides the player. */
    public static boolean isHidden(Player player, List<? extends Tile> tiles) {
        HidingVisitor visitor = new HidingVisitor(player);
        for (Tile tile : tiles) {
            if (tile.accept(visitor)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public Boolean visitBush(Bush bush) {
        return bush.isTouching(player);
    }

    @Override
    public Boolean visitBluePuddle(BluePuddle puddle) {
        return false;
    }

    @Override
    public Boolean visitRedPuddle(RedPuddle puddle) {
        return false;
    }

    @Override
    public Boolean visitBlackPuddle(BlackPuddle puddle) {
        return false;
    }

    @Override
    public Boolean visitWall(Wall wall) {
        return false;
    }
}
