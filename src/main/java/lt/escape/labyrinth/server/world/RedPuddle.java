package lt.escape.labyrinth.server.world;

import lt.escape.labyrinth.server.world.visitor.TileVisitor;

/**
 * Lava/fire puddle, slows the "water" character. Assumption: player 1
 * is the blue/water character (matches GamePanel drawing player1 with
 * the blue sprite) -- flip AFFECTED_PLAYER_ID below if that's backwards.
 *
 * What the puddle does to a player is in PlayerContactVisitor.
 */
public class RedPuddle extends Tile {
    public static final int AFFECTED_PLAYER_ID = 1;
    public static final double SLOWED_SPEED = 1.5;

    public RedPuddle(double positionX, double positionY, double width, double height) {
        super(positionX, positionY, width, height);
    }

    public int getAffectedPlayerId() {
        return AFFECTED_PLAYER_ID;
    }

    public double getSlowedSpeed() {
        return SLOWED_SPEED;
    }

    @Override
    public <R> R accept(TileVisitor<R> visitor) {
        return visitor.visitRedPuddle(this);
    }
}
