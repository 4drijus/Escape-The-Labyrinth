package lt.escape.labyrinth.server.level.menu;

import lt.escape.labyrinth.server.interactive.InteractiveElementFactory;
import lt.escape.labyrinth.server.interactive.NormalElementFactory;
import lt.escape.labyrinth.server.level.EasyLevelBuilder;
import lt.escape.labyrinth.server.level.ILevelBuilder;
import lt.escape.labyrinth.server.level.Level;
import lt.escape.labyrinth.server.level.LevelLayout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Speed and memory of the level menu with proxies vs. with real entries.
 *
 * Usage: ProxyBenchmark proxy|real [levels]   (default 2000 levels)
 *
 * Scenarios, each repeated {@value #ROUNDS} times (median reported):
 * <ol>
 *   <li>open menu      -- create the menu with N entries (REAL builds every level now)</li>
 *   <li>play 1 level   -- open menu + get level 1 (the usual case: players play one level)</li>
 *   <li>play all       -- open menu + get every level once (worst case for the proxy)</li>
 *   <li>repeat access  -- getLevel() on an already-built level, ns per call (proxy overhead)</li>
 * </ol>
 * Heap is measured after the scenario, with the result kept reachable.
 *
 * The Medium and Hard builders write to a Swing log window while building,
 * which would dominate the timings, so the benchmark uses the Easy builder
 * on all four layouts (cave, plains, hill, tower in turn).
 */
public final class ProxyBenchmark {

    private static final int ROUNDS = 5;
    private static final int REPEAT_CALLS = 1_000_000;

    // keeps measured objects reachable while memory is measured
    private static volatile Object retained;
    private static volatile Object sink;

    private ProxyBenchmark() {
    }

    private static List<LevelDescriptor> descriptors(int count) {
        InteractiveElementFactory factory = new NormalElementFactory();
        List<LevelDescriptor> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            LevelLayout layout = switch (i % 4) {
                case 0 -> LevelLayout.cave();
                case 1 -> LevelLayout.plains();
                case 2 -> LevelLayout.hill();
                default -> LevelLayout.tower();
            };
            ILevelBuilder builder = new EasyLevelBuilder(factory, layout);
            list.add(new LevelDescriptor(i + 1, "Level " + (i + 1), "Easy", builder));
        }
        return list;
    }

    private static LevelMenu openMenu(LevelMenu.Mode mode, List<LevelDescriptor> descriptors) {
        LevelMenu menu = LevelMenu.create(mode, descriptors, false);
        menu.getProgress().unlockUpTo(descriptors.size()); // benchmark measures cost, not locks
        return menu;
    }

    private static LevelMenu playOne(LevelMenu.Mode mode, List<LevelDescriptor> descriptors) {
        LevelMenu menu = openMenu(mode, descriptors);
        sink = menu.entry(1).getLevel();
        return menu;
    }

    private static LevelMenu playAll(LevelMenu.Mode mode, List<LevelDescriptor> descriptors) {
        LevelMenu menu = openMenu(mode, descriptors);
        for (ILevelEntry entry : menu.getEntries()) {
            sink = entry.getLevel();
        }
        return menu;
    }

    private static double repeatAccessNanosPerCall(LevelMenu.Mode mode, List<LevelDescriptor> descriptors) {
        ILevelEntry entry = openMenu(mode, descriptors.subList(0, 1)).entry(1);
        entry.getLevel(); // build it first: we only measure the call itself
        // every result is consumed, so the JIT cannot drop the calls
        long checksum = 0;
        long start = System.nanoTime();
        for (int i = 0; i < REPEAT_CALLS; i++) {
            Level level = entry.getLevel();
            checksum += System.identityHashCode(level);
        }
        long elapsed = System.nanoTime() - start;
        sink = checksum;
        return (double) elapsed / REPEAT_CALLS;
    }

    private static long usedMemory() {
        Runtime runtime = Runtime.getRuntime();
        return runtime.totalMemory() - runtime.freeMemory();
    }

    private static void settleMemory() throws InterruptedException {
        // GC requests are best-effort; heap measurements are approximate
        for (int i = 0; i < 3; i++) {
            System.gc();
            Thread.sleep(100);
        }
    }

    private static double median(double[] values) {
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        return sorted[sorted.length / 2];
    }

    /** @return {median ms, median KiB} */
    private static double[] measure(String name, Supplier<Object> scenario) throws InterruptedException {
        double[] times = new double[ROUNDS];
        double[] memory = new double[ROUNDS];
        for (int round = 0; round < ROUNDS; round++) {
            retained = null;
            sink = null;
            settleMemory();
            long before = usedMemory();

            long start = System.nanoTime();
            retained = scenario.get();
            long elapsed = System.nanoTime() - start;

            sink = null;
            settleMemory();
            long after = usedMemory();

            times[round] = elapsed / 1_000_000.0;
            memory[round] = (after - before) / 1024.0;
        }
        double[] result = {median(times), median(memory)};
        System.out.printf(Locale.ROOT, "%-14s time=%10.3f ms   heap=%10.1f KiB%n", name, result[0], result[1]);
        return result;
    }

    public static void main(String[] args) throws InterruptedException {
        if (args.length < 1 || (!args[0].equals("proxy") && !args[0].equals("real"))) {
            System.out.println("Usage: ProxyBenchmark proxy|real [levels]");
            return;
        }
        LevelMenu.Mode mode = args[0].equals("proxy") ? LevelMenu.Mode.PROXY : LevelMenu.Mode.REAL;
        int count = args.length > 1 ? Integer.parseInt(args[1]) : 2000;
        if (count <= 0) {
            throw new IllegalArgumentException("Level count must be positive");
        }

        List<LevelDescriptor> descriptors = descriptors(count);

        // warm up both implementations so the JIT has compiled the hot paths
        for (int i = 0; i < 5; i++) {
            retained = playAll(LevelMenu.Mode.PROXY, descriptors(50));
            retained = playAll(LevelMenu.Mode.REAL, descriptors(50));
            repeatAccessNanosPerCall(LevelMenu.Mode.PROXY, descriptors);
            repeatAccessNanosPerCall(LevelMenu.Mode.REAL, descriptors);
        }

        System.out.printf(Locale.ROOT, "Mode=%s, levels=%d, rounds=%d (medians)%n%n", args[0], count, ROUNDS);
        measure("open menu", () -> openMenu(mode, descriptors));
        measure("play 1 level", () -> playOne(mode, descriptors));
        measure("play all", () -> playAll(mode, descriptors));

        double[] perCall = new double[ROUNDS];
        for (int i = 0; i < ROUNDS; i++) {
            perCall[i] = repeatAccessNanosPerCall(mode, descriptors);
        }
        System.out.printf(Locale.ROOT, "%-14s %.2f ns per getLevel() (%d calls)%n",
                "repeat access", median(perCall), REPEAT_CALLS);
    }
}
