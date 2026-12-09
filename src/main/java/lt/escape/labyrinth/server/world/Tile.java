package lt.escape.labyrinth.server.world;

import lt.escape.labyrinth.server.GameConstants;
import lt.escape.labyrinth.server.world.visitor.TileVisitor;
import lt.escape.labyrinth.shared.Player;

/**
 * Base class for fixed level terrain: walls, bushes, puddles. Unlike
 * Enemy/Bullet, tiles never move on their own.
 *
 * VISITOR pattern -- Element. Tiles only hold their data; what the game
 * does with them (contact effects, what the client draws, hiding from
 * turrets, the level report) lives in TileVisitor classes. Each subclass
 * implements accept() by calling its own visit method.
 */
public abstract class Tile extends GameObject {
    protected Tile(double positionX, double positionY, double width, double height) {
        super(positionX, positionY, width, height);
    }

    /** Uses the player's whole 40x40 box, so a puddle lying on the floor is touched by a player standing on it. */
    public boolean isTouching(Player player) {
        return intersects(player.getX(), player.getY(),
                GameConstants.PLAYER_WIDTH, GameConstants.PLAYER_HEIGHT);
    }

    /** Double dispatch: calls the visit method for this tile's concrete class. */
    public abstract <R> R accept(TileVisitor<R> visitor);
}
