package lt.escape.labyrinth.server.engine;

import lt.escape.labyrinth.server.enemy.Enemy;
import lt.escape.labyrinth.server.enemy.Turret;

import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Predicate;

/**
 * ITERATOR: walks EnemySystem's enemies and returns only the turrets that
 * pass the condition (a lambda), in the same order. Other enemies (spiky
 * bushes) and turrets that fail the condition are skipped.
 * Used through EnemySystem.turrets(condition), e.g. turrets(Turret::isOutOfAmmo).
 */
final class TurretIterator implements Iterator<Turret> {

    private final List<Enemy> enemies;
    private final Predicate<Turret> condition;
    private int index = 0;
    private Turret nextMatch;

    TurretIterator(List<Enemy> enemies, Predicate<Turret> condition) {
        this.enemies = enemies;
        this.condition = condition;
    }

    @Override
    public boolean hasNext() {
        while (nextMatch == null && index < enemies.size()) {
            if (enemies.get(index++) instanceof Turret turret && condition.test(turret)) {
                nextMatch = turret;
            }
        }
        return nextMatch != null;
    }

    @Override
    public Turret next() {
        if (!hasNext()) {
            throw new NoSuchElementException();
        }
        Turret match = nextMatch;
        nextMatch = null;
        return match;
    }
}
