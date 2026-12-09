package lt.escape.labyrinth.server.world;

import lt.escape.labyrinth.server.world.visitor.TileVisitor;

/**
 * "Krūmas, kuriame žaidėjas gali pasislėpti nuo tureto atakų" -- a bush
 * the player can hide inside to avoid turret attacks. Standing in a bush
 * has no direct effect on the player; HidingVisitor decides that a player
 * inside it is hidden, and EnemySystem does not let enemies target them.
 */
public class Bush extends Tile {
    public Bush(double positionX, double positionY, double width, double height) {
        super(positionX, positionY, width, height);
    }

    @Override
    public <R> R accept(TileVisitor<R> visitor) {
        return visitor.visitBush(this);
    }
}
