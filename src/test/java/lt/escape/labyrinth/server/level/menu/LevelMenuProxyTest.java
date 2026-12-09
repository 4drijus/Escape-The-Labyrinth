package lt.escape.labyrinth.server.level.menu;

import lt.escape.labyrinth.server.interactive.NormalElementFactory;
import lt.escape.labyrinth.server.level.EasyLevelBuilder;
import lt.escape.labyrinth.server.level.Level;
import lt.escape.labyrinth.server.level.LevelLayout;

import java.util.List;

/** Dependency-free checks of the level menu's Proxy pattern. */
public final class LevelMenuProxyTest {

    public static void main(String[] args) {
        testDelayedCreation();
        testSecurity();
        testCachingAndStatistics();
        testRealEntriesAreEagerAndOpen();
        System.out.println("All level menu proxy tests passed.");
    }

    private static List<LevelDescriptor> levels() {
        NormalElementFactory factory = new NormalElementFactory();
        return List.of(
                new LevelDescriptor(1, "Cave", "Easy", new EasyLevelBuilder(factory, LevelLayout.cave())),
                new LevelDescriptor(2, "Plains", "Easy", new EasyLevelBuilder(factory, LevelLayout.plains())),
                new LevelDescriptor(3, "Hill", "Easy", new EasyLevelBuilder(factory, LevelLayout.hill())));
    }

    private static void testDelayedCreation() {
        LevelMenu menu = LevelMenu.create(LevelMenu.Mode.PROXY, levels(), false);
        for (ILevelEntry entry : menu.getEntries()) {
            check(entry instanceof LevelEntryProxy, "PROXY mode must create proxies");
            check(!entry.isLoaded(), "no level may be built when the menu opens");
        }
        check("Plains".equals(menu.entry(2).getName()), "name is answered without building");
        check(!menu.entry(2).isLoaded(), "reading the name must not build the level");

        Level level = menu.entry(1).getLevel();
        check(level != null && menu.entry(1).isLoaded(), "first getLevel() builds the level");
        check(!menu.entry(2).isLoaded() && !menu.entry(3).isLoaded(), "other levels stay unbuilt");
    }

    private static void testSecurity() {
        LevelMenu menu = LevelMenu.create(LevelMenu.Mode.PROXY, levels(), false);
        check(menu.entry(1).isUnlocked() && !menu.entry(2).isUnlocked(), "only level 1 starts unlocked");
        try {
            menu.entry(3).getLevel();
            throw new AssertionError("locked level must be refused");
        } catch (LevelLockedException expected) {
            check(expected.getLevelNumber() == 3, "exception names the level");
        }
        check(!menu.entry(3).isLoaded(), "a refused level is not built");
        check(((LevelEntryProxy) menu.entry(3)).getDeniedCount() == 1, "refusal is counted");

        menu.markCompleted(1);
        check(menu.entry(2).isUnlocked() && !menu.entry(3).isUnlocked(), "finishing 1 unlocks only 2");
        check(menu.entry(2).getLevel() != null, "unlocked level opens");
    }

    private static void testCachingAndStatistics() {
        LevelMenu menu = LevelMenu.create(LevelMenu.Mode.PROXY, levels(), false);
        LevelEntryProxy proxy = (LevelEntryProxy) menu.entry(1);
        check(proxy.getBuildNanos() == -1, "no build time before first use");
        Level first = proxy.getLevel();
        Level second = proxy.getLevel();
        check(first == second, "proxy caches the built level");
        check(proxy.getOpenCount() == 2, "proxy counts every open");
        check(proxy.getBuildNanos() > 0, "proxy records build time");
    }

    private static void testRealEntriesAreEagerAndOpen() {
        LevelMenu menu = LevelMenu.create(LevelMenu.Mode.REAL, levels(), false);
        for (ILevelEntry entry : menu.getEntries()) {
            check(entry instanceof RealLevelEntry, "REAL mode must create real entries");
            check(entry.isLoaded() && entry.isUnlocked(), "real entries are built and open up front");
        }
        check(menu.entry(3).getLevel() != null, "real entry has no lock");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
