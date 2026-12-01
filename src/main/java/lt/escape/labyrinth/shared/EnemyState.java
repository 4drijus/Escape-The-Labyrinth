package lt.escape.labyrinth.shared;

public class EnemyState {
    private final EnemyType type;
    private double x;
    private double y;
    private boolean reloading; // turrets only: true while the reload animation should show

    public EnemyState(EnemyType type, double x, double y) {
        this.type = type;
        this.x = x;
        this.y = y;
    }

    public EnemyType getType() {
        return type;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public void setX(double x) {
        this.x = x;
    }

    public void setY(double y) {
        this.y = y;
    }

    public boolean isReloading() {
        return reloading;
    }

    public void setReloading(boolean reloading) {
        this.reloading = reloading;
    }
}