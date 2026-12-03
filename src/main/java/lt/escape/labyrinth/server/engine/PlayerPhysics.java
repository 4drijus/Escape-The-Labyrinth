package lt.escape.labyrinth.server.engine;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static lt.escape.labyrinth.server.GameConstants.PLAYER_HEIGHT;
import static lt.escape.labyrinth.server.GameConstants.PLAYER_WIDTH;
import lt.escape.labyrinth.server.collision.CollisionObstacle;
import lt.escape.labyrinth.server.collision.DoorCollisionAdapter;
import lt.escape.labyrinth.server.collision.LiftCollisionAdapter;
import lt.escape.labyrinth.server.collision.WallCollisionAdapter;
import lt.escape.labyrinth.server.level.Level;
import lt.escape.labyrinth.server.world.Lift;
import lt.escape.labyrinth.server.world.Wall;
import lt.escape.labyrinth.shared.Player;
import lt.escape.labyrinth.shared.PlayerCommand;
import lt.escape.labyrinth.shared.StateManager;

/**
 * SUBSYSTEM: how players move. Turns commands into velocities, applies gravity,
 * and resolves collisions. Walls and closed doors block movement through a
 * common CollisionObstacle interface.
 * Lifts count as solid too, so a player standing on one rides it.
 */
final class PlayerPhysics {

    private static final double GRAVITY = 0.5;

    private final StateManager stateManager = StateManager.getInstance();
    private List<CollisionObstacle> obstacles = List.of();
    private double levelWidth;

    void load(Level level) {
        List<CollisionObstacle> loaded = new ArrayList<>();

        for (Wall wall : level.getWalls()) {
            loaded.add(new WallCollisionAdapter(wall));
        }

        for (Lift lift : level.getLifts()) {
            loaded.add(new LiftCollisionAdapter(lift));
        }

        if (level.getDoor() != null) {
            loaded.add(new DoorCollisionAdapter(level.getDoor()));
        }

        obstacles = List.copyOf(loaded);
        levelWidth = level.getWidth();
    }

    /**
     * Puts both players at the level's start positions, standing still.
     */
    void placeAtStart(Level level, Player player1, Player player2) {
        place(player1, level.getPlayer1StartX(), level.getPlayer1StartY());
        place(player2, level.getPlayer2StartX(), level.getPlayer2StartY());
    }

    private void place(Player player, double x, double y) {
        synchronized (player) {
            player.setX(x);
            player.setY(y);
            player.setVelocityX(0);
            player.setVelocityY(0);
            stateManager.updateAfterPhysics(player);
        }
    }

    void applyCommand(Player player, PlayerCommand command) {
        stateManager.handleCommand(player, command);
    }

    void update(Player player) {
        synchronized (player) {
            moveHorizontally(player);
            moveVertically(player);
            stateManager.updateAfterPhysics(player);
        }
    }

    private void moveHorizontally(Player player) {
        double newX = player.getX() + player.getVelocityX();
        newX = Math.max(0, Math.min(newX, levelWidth - PLAYER_WIDTH));

        for (CollisionObstacle obstacle : obstacles) {
            if (!obstacle.blocksMovement()) {
                continue;
            }

            Rectangle2D bounds = obstacle.getBounds();

            if (bounds.intersects(
                    newX, player.getY(), PLAYER_WIDTH, PLAYER_HEIGHT
            )) {
                if (player.getVelocityX() > 0) {
                    newX = bounds.getMinX() - PLAYER_WIDTH; // moving right -> stop at obstacle's left edge
                } else if (player.getVelocityX() < 0) {
                    newX = bounds.getMaxX(); // moving left -> stop at obstacle's right edge
                }
            }
        }

        player.setX(newX);
    }

    private void moveVertically(Player player) {
        player.setVelocityY(player.getVelocityY() + GRAVITY);
        double newY = player.getY() + player.getVelocityY();

        boolean onGround = false;

        for (CollisionObstacle obstacle : obstacles) {
            if (!obstacle.blocksMovement()) {
                continue;
            }

            Rectangle2D bounds = obstacle.getBounds();

            if (bounds.intersects(
                    player.getX(), newY, PLAYER_WIDTH, PLAYER_HEIGHT
            )) {
                if (player.getVelocityY() > 0) {
                    // falling -> land on top of the obstacle
                    newY = bounds.getMinY() - PLAYER_HEIGHT;
                    player.setVelocityY(0);
                    onGround = true;
                } else if (player.getVelocityY() < 0) {
                    // jumping -> bump into the obstacle's underside
                    newY = bounds.getMaxY();
                    player.setVelocityY(0);
                }
            }
        }

        player.setY(newY);
        player.setOnGround(onGround);
    }
}
