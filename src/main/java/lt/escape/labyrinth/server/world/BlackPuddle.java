package lt.escape.labyrinth.server.world;

import lt.escape.labyrinth.server.world.visitor.TileVisitor;

/**
 * "Juoda bala žalinga abiejiems žaidėjams" -- harmful to both players, no exceptions.
 * What the puddle does to a player is in PlayerContactVisitor.
 */
public class BlackPuddle extends Tile {
    private final int damageAmount;

    public BlackPuddle(double positionX, double positionY, double width, double height, int damageAmount) {
        super(positionX, positionY, width, height);
        this.damageAmount = damageAmount;
    }

    public int getDamageAmount() {
        return damageAmount;
    }

    @Override
    public <R> R accept(TileVisitor<R> visitor) {
        return visitor.visitBlackPuddle(this);
    }
}
