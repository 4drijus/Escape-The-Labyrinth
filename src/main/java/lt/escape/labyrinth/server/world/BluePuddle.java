package lt.escape.labyrinth.server.world;

import lt.escape.labyrinth.server.world.visitor.TileVisitor;

/**
 * "Viena iš jų žalinga vienam žaidėjui" -- water puddle, slows the
 * "fire" character. Assumption: player 2 is the red/fire character
 * (matches GamePanel drawing player2 with the red sprite) -- flip
 * AFFECTED_PLAYER_ID below if that mapping is backwards in your build.
 *
 * What the puddle does to a player is in PlayerContactVisitor.
 */
public class BluePuddle extends Tile {
    public static final int AFFECTED_PLAYER_ID = 2;
    public static final double SLOWED_SPEED = 1.5;

    public BluePuddle(double positionX, double positionY, double width, double height) {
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
        return visitor.visitBluePuddle(this);
    }
}
