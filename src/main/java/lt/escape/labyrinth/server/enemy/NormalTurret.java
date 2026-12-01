package lt.escape.labyrinth.server.enemy;

import lt.escape.labyrinth.shared.EnemyType;

public class NormalTurret extends Turret {

    /** Reloads for 6 s after every 5 bullets. */
    private static final int MAGAZINE_SIZE = 5;
    private static final double RELOAD_SECONDS = 6.0;

    private final int damage;

    public NormalTurret(double x, double y, int damage, int firingIntervalMs) {
        super(x, y, firingIntervalMs, MAGAZINE_SIZE, RELOAD_SECONDS);
        this.damage = damage;
    }

    private NormalTurret(NormalTurret source) {
        super(source);
        this.damage = source.damage;
    }

    @Override
    public NormalTurret copy() {
        return new NormalTurret(this);
    }

    @Override
    protected Bullet createBullet(double x, double y, double directionX, double directionY) {
        return new NormalBullet(x, y, directionX, directionY, damage);
    }

    @Override
    public EnemyType getType() {
        return EnemyType.TURRET;
    }
}
