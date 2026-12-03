package lt.escape.labyrinth.server.world.visitor;

import lt.escape.labyrinth.server.world.BlackPuddle;
import lt.escape.labyrinth.server.world.BluePuddle;
import lt.escape.labyrinth.server.world.Bush;
import lt.escape.labyrinth.server.world.RedPuddle;
import lt.escape.labyrinth.server.world.Tile;
import lt.escape.labyrinth.server.world.Wall;

import java.util.List;
import java.util.Locale;

/**
 * VISITOR #4 -- a readable description of the level's terrain.
 *
 * Unlike the other visitors it keeps state while it visits: it counts the
 * tiles by kind and collects one line per tile. The server prints the
 * report when a level is loaded.
 */
public final class TileReportVisitor implements TileVisitor<String> {

    private final StringBuilder lines = new StringBuilder();
    private int slowing;
    private int damaging;
    private int hiding;
    private int walls;

    /** Visits every tile and returns the whole report. */
    public static String report(List<? extends Tile> tiles) {
        TileReportVisitor visitor = new TileReportVisitor();
        for (Tile tile : tiles) {
            tile.accept(visitor);
        }
        return visitor.getReport();
    }

    @Override
    public String visitBluePuddle(BluePuddle puddle) {
        slowing++;
        return add(puddle, "Blue puddle", "slows player " + puddle.getAffectedPlayerId());
    }

    @Override
    public String visitRedPuddle(RedPuddle puddle) {
        slowing++;
        return add(puddle, "Red puddle", "slows player " + puddle.getAffectedPlayerId());
    }

    @Override
    public String visitBlackPuddle(BlackPuddle puddle) {
        damaging++;
        return add(puddle, "Black puddle", "-" + puddle.getDamageAmount() + " HP to both players");
    }

    @Override
    public String visitBush(Bush bush) {
        hiding++;
        return add(bush, "Bush", "hides a player from turrets");
    }

    @Override
    public String visitWall(Wall wall) {
        walls++;
        return add(wall, "Wall", "blocks movement");
    }

    public int getSlowingCount() {
        return slowing;
    }

    public int getDamagingCount() {
        return damaging;
    }

    public int getHidingCount() {
        return hiding;
    }

    public int getWallCount() {
        return walls;
    }

    public String getReport() {
        return String.format(Locale.ROOT,
                "Terrain: %d slowing, %d damaging, %d hiding, %d walls%n%s",
                slowing, damaging, hiding, walls, lines);
    }

    private String add(Tile tile, String name, String effect) {
        String line = String.format(Locale.ROOT, "  %-12s at (%.0f, %.0f): %s",
                name, tile.getPositionX(), tile.getPositionY(), effect);
        lines.append(line).append(System.lineSeparator());
        return line;
    }
}
