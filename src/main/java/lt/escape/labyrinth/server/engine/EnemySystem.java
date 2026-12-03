package lt.escape.labyrinth.server.engine;

import lt.escape.labyrinth.server.enemy.Bullet;
import lt.escape.labyrinth.server.enemy.Enemy;
import lt.escape.labyrinth.server.enemy.SpikyBush;
import lt.escape.labyrinth.server.enemy.Turret;
import lt.escape.labyrinth.server.level.Level;
import lt.escape.labyrinth.server.world.Tile;
import lt.escape.labyrinth.server.world.Wall;
import lt.escape.labyrinth.server.world.visitor.HidingVisitor;
import lt.escape.labyrinth.shared.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;

import static lt.escape.labyrinth.server.GameConstants.BULLET_SIZE;

/**
 * SUBSYSTEM: everything that hurts. Moves the enemies (each through its own
 * Strategy), collects the bullets they fire, flies the bullets (walls stop
 * them, players get hit), and applies contact damage from spiky bushes.
 * ITERATOR's aggregate and client for reloading: turrets(condition) hands out
 * a TurretIterator over the enemies, and update() reloads the turrets it selects.
 */
final class EnemySystem {

    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Bullet> bullets = new ArrayList<>();
    private List<Wall> walls = List.of();
    private List<Tile> tiles = List.of();
    private double levelWidth;
    private double levelHeight;

    void load(Level level) {
        enemies.clear();
        enemies.addAll(level.getEnemies());
        bullets.clear();
        walls = level.getWalls();
        tiles = level.getTiles();
        levelWidth = level.getWidth();
        levelHeight = level.getHeight();
    }

    void update(List<Player> players, double deltaTime) {
        // Visitor: players hiding in a bush are left out, so turrets don't aim at them
        // and chasers don't follow them. Bullets already flying can still hit anyone.
        List<Player> visible = visiblePlayers(players);
        for (Enemy enemy : enemies) {
            bullets.addAll(enemy.update(visible, walls, deltaTime));
        }

        // Iterator: select the turrets that fired their whole magazine and reload them.
        turrets(Turret::isOutOfAmmo).forEach(Turret::reload);

        updateBullets(players, deltaTime);
        applyContactDamage(players);
    }

    private List<Player> visiblePlayers(List<Player> players) {
        List<Player> visible = new ArrayList<>(players.size());
        for (Player player : players) {
            if (!HidingVisitor.isHidden(player, tiles)) {
                visible.add(player);
            }
        }
        return visible;
    }

    /** Only the turrets that pass the condition, e.g. turrets(Turret::isOutOfAmmo). */
    Iterable<Turret> turrets(Predicate<Turret> condition) {
        return () -> new TurretIterator(enemies, condition);
    }

    private void updateBullets(List<Player> players, double deltaTime) {
        Iterator<Bullet> it = bullets.iterator();
        while (it.hasNext()) {
            Bullet bullet = it.next();
            bullet.update(deltaTime);

            if (bullet.isOutOfBounds(levelWidth, levelHeight) || hitsWall(bullet)) {
                it.remove();
                continue;
            }

            for (Player player : players) {
                if (bullet.hits(player)) {
                    bullet.onHit(player);
                    it.remove();
                    break;
                }
            }
        }
    }

    private boolean hitsWall(Bullet bullet) {
        for (Wall wall : walls) {
            if (wall.intersects(bullet.getX(), bullet.getY(), BULLET_SIZE, BULLET_SIZE)) {
                return true;
            }
        }
        return false;
    }

    /** Enemies like SpikyBush that damage on contact rather than by firing. */
    private void applyContactDamage(List<Player> players) {
        for (Enemy enemy : enemies) {
            if (enemy instanceof SpikyBush bush) {
                for (Player player : players) {
                    if (bush.isTouching(player)) {
                        bush.damage(player);
                    }
                }
            }
        }
    }

    /** Puts saved bullets back in flight -- used when a checkpoint is loaded. */
    void addBullets(List<Bullet> saved) {
        bullets.addAll(saved);
    }

    List<Enemy> getEnemies() {
        return Collections.unmodifiableList(enemies);
    }

    List<Bullet> getBullets() {
        return Collections.unmodifiableList(bullets);
    }
}