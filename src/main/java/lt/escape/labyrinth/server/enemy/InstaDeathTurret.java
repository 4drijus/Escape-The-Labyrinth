package lt.escape.labyrinth.server.enemy;

import lt.escape.labyrinth.shared.EnemyType;

public class InstaDeathTurret extends Turret {

    /** Reloads for 6 s after every 2 bullets. */
    private static final int MAGAZINE_SIZE = 2;
    private static final double RELOAD_SECONDS = 6.0;

    public InstaDeathTurret(double x, double y, int firingIntervalMs) {
        super(x, y, firingIntervalMs, MAGAZINE_SIZE, RELOAD_SECONDS);
    }

    private InstaDeathTurret(InstaDeathTurret source) {
        super(source);
    }

    @Override
    public InstaDeathTurret copy() {
        return new InstaDeathTurret(this);
    }

    @Override
    protected Bullet createBullet(double x, double y, double directionX, double directionY) {
        return new InstaDeathBullet(x, y, directionX, directionY);
    }

    @Override
    public EnemyType getType() {
        return EnemyType.INSTA_DEATH_TURRET;
    }
}
