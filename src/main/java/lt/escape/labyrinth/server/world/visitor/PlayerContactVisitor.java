package lt.escape.labyrinth.server.world.visitor;

import lt.escape.labyrinth.server.world.BlackPuddle;
import lt.escape.labyrinth.server.world.BluePuddle;
import lt.escape.labyrinth.server.world.Bush;
import lt.escape.labyrinth.server.world.RedPuddle;
import lt.escape.labyrinth.server.world.Wall;
import lt.escape.labyrinth.shared.Player;

/**
 * VISITOR #1 -- what touching a tile does to a player.
 *
 * Blue puddle slows player 2, red puddle slows player 1, black puddle hurts
 * both. Bush and wall do nothing here (a bush hides -- see HidingVisitor;
 * a wall blocks -- see PlayerPhysics). Used by InteractionSystem every tick
 * for each tile a player touches.
 */
public final class PlayerContactVisitor implements TileVisitor<Void> {

    private final Player player;

    public PlayerContactVisitor(Player player) {
        this.player = player;
    }

    @Override
    public Void visitBluePuddle(BluePuddle puddle) {
        slowDown(puddle.getAffectedPlayerId(), puddle.getSlowedSpeed());
        return null;
    }

    @Override
    public Void visitRedPuddle(RedPuddle puddle) {
        slowDown(puddle.getAffectedPlayerId(), puddle.getSlowedSpeed());
        return null;
    }

    @Override
    public Void visitBlackPuddle(BlackPuddle puddle) {
        player.takeDamage(puddle.getDamageAmount());
        return null;
    }

    @Override
    public Void visitBush(Bush bush) {
        return null;
    }

    @Override
    public Void visitWall(Wall wall) {
        return null;
    }

    /** Caps the player's horizontal speed, but only for the player this puddle affects. */
    private void slowDown(int affectedPlayerId, double maxSpeed) {
        if (player.getPlayerId() != affectedPlayerId) {
            return;
        }
        if (player.getVelocityX() > maxSpeed) {
            player.setVelocityX(maxSpeed);
        } else if (player.getVelocityX() < -maxSpeed) {
            player.setVelocityX(-maxSpeed);
        }
    }
}
