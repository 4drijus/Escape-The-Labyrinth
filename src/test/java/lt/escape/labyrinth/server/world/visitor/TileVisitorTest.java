package lt.escape.labyrinth.server.world.visitor;

import lt.escape.labyrinth.server.world.BlackPuddle;
import lt.escape.labyrinth.server.world.BluePuddle;
import lt.escape.labyrinth.server.world.Bush;
import lt.escape.labyrinth.server.world.RedPuddle;
import lt.escape.labyrinth.server.world.Tile;
import lt.escape.labyrinth.server.world.Wall;
import lt.escape.labyrinth.shared.Player;
import lt.escape.labyrinth.shared.TileType;

import java.util.List;

/** Dependency-free checks of the tile visitors. */
public final class TileVisitorTest {

    public static void main(String[] args) {
        testContactSlowsOnlyTheAffectedPlayer();
        testBlackPuddleHurtsBoth();
        testTileTypes();
        testHidingInBush();
        testReport();
        System.out.println("All tile visitor tests passed.");
    }

    private static void testContactSlowsOnlyTheAffectedPlayer() {
        Player water = new Player(1, 100, 100);
        Player fire = new Player(2, 100, 100);
        water.setVelocityX(5);
        fire.setVelocityX(-5);

        Tile blue = new BluePuddle(100, 130, 50, 10);
        blue.accept(new PlayerContactVisitor(water));
        blue.accept(new PlayerContactVisitor(fire));
        check(water.getVelocityX() == 5, "blue puddle must not slow player 1");
        check(fire.getVelocityX() == -BluePuddle.SLOWED_SPEED, "blue puddle slows player 2");

        fire.setVelocityX(5);
        Tile red = new RedPuddle(100, 130, 50, 10);
        red.accept(new PlayerContactVisitor(water));
        red.accept(new PlayerContactVisitor(fire));
        check(water.getVelocityX() == RedPuddle.SLOWED_SPEED, "red puddle slows player 1");
        check(fire.getVelocityX() == 5, "red puddle must not slow player 2");
    }

    private static void testBlackPuddleHurtsBoth() {
        Player water = new Player(1, 100, 100);
        Player fire = new Player(2, 100, 100);
        int start = water.getHealth();
        Tile black = new BlackPuddle(100, 130, 50, 10, 1);
        black.accept(new PlayerContactVisitor(water));
        black.accept(new PlayerContactVisitor(fire));
        check(water.getHealth() == start - 1 && fire.getHealth() == start - 1, "black puddle hurts both");

        int before = water.getHealth();
        new Bush(100, 100, 40, 40).accept(new PlayerContactVisitor(water));
        check(water.getHealth() == before, "bush does no damage");
    }

    private static void testTileTypes() {
        check(new BluePuddle(0, 0, 1, 1).accept(TileTypeVisitor.INSTANCE) == TileType.BLUE_PUDDLE, "blue type");
        check(new RedPuddle(0, 0, 1, 1).accept(TileTypeVisitor.INSTANCE) == TileType.RED_PUDDLE, "red type");
        check(new BlackPuddle(0, 0, 1, 1, 1).accept(TileTypeVisitor.INSTANCE) == TileType.BLACK_PUDDLE, "black type");
        check(new Bush(0, 0, 1, 1).accept(TileTypeVisitor.INSTANCE) == TileType.BUSH, "bush type");
        try {
            new Wall(0, 0, 1, 1).accept(TileTypeVisitor.INSTANCE);
            throw new AssertionError("walls are not tiles for the client");
        } catch (IllegalArgumentException expected) {
            // ok
        }
    }

    private static void testHidingInBush() {
        List<Tile> tiles = List.of(new Bush(100, 100, 40, 40), new BlackPuddle(300, 130, 50, 10, 1));
        Player inBush = new Player(1, 100, 100);
        Player onPuddle = new Player(2, 300, 100);
        check(HidingVisitor.isHidden(inBush, tiles), "player in the bush is hidden");
        check(!HidingVisitor.isHidden(onPuddle, tiles), "a puddle does not hide");
    }

    private static void testReport() {
        TileReportVisitor report = new TileReportVisitor();
        for (Tile tile : List.of(new BluePuddle(0, 0, 1, 1), new RedPuddle(0, 0, 1, 1),
                new BlackPuddle(0, 0, 1, 1, 1), new Bush(0, 0, 1, 1), new Wall(0, 0, 1, 1))) {
            tile.accept(report);
        }
        check(report.getSlowingCount() == 2 && report.getDamagingCount() == 1
                && report.getHidingCount() == 1 && report.getWallCount() == 1, "report counts each kind");
        check(report.getReport().contains("Black puddle"), "report lists the tiles");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
