package lt.escape.labyrinth;

import lt.escape.labyrinth.client.Assets;
import lt.escape.labyrinth.client.GameWindow;
import lt.escape.labyrinth.client.NetworkClient;
import lt.escape.labyrinth.client.console.CommandFailed;
import lt.escape.labyrinth.client.console.CommandParser;
import lt.escape.labyrinth.client.console.ConsoleContext;

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.awt.Toolkit;
import java.io.IOException;
import java.io.InputStream;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The gameplay test suite -- like a browser-testing tool, but for the game.
 *
 * Starts a real server (its own process, on a free port), connects two real
 * clients and runs the tests in game-tests.txt. Every line of a test is a
 * console command for player 1 or player 2 ("p1 right 30", "p2 expect door
 * open"); a test fails at the first command that fails.
 *
 * MEMENTO: the runner takes the snapshot "start" once, and every test begins
 * with "restore start", so no test sees what the test before it did.
 *
 * Run it with no arguments (game-tests.txt from the classpath, or
 * src/test/resources/game-tests.txt), or pass the path of another tests file.
 * It shows the two test players' game windows while it runs; add
 * --console-only to just print the results.
 */
public class GameTestRunner {

    private record Line(int number, int player, String command) { }

    private record Test(String name, List<Line> lines) { }

    /** The two test players' game windows, so you can see the tests being played; null with --console-only. */
    private static GameWindow[] windows;

    public static void main(String[] args) throws Exception {
        // Game windows by default; --console-only (or no display at all) just prints the results.
        boolean watch = !Arrays.asList(args).contains("--console-only") && !GraphicsEnvironment.isHeadless();
        String[] files = Arrays.stream(args).filter(arg -> !arg.equals("--console-only")).toArray(String[]::new);
        List<Test> tests = parse(readSuite(files));
        Path serverLog = Files.createTempFile("game-tests-server-", ".log");
        int port = freePort();
        Process server = startServer(port, serverLog);

        int failed = 0;
        long suiteStart = System.nanoTime();
        try {
            NetworkClient player1 = connect(port, server);
            NetworkClient player2 = connect(port, server);
            player1.awaitTicks(5); // both clients have the first level by now
            player2.awaitTicks(5);
            if (watch) {
                openWindows(player1, player2);
            }

            CommandParser parser = new CommandParser();
            List<String> setupOutput = new ArrayList<>();
            parser.parse("snapshot start").interpret(context(player1, setupOutput));

            System.out.println();
            System.out.println("Gameplay tests (" + tests.size() + ")   server log: " + serverLog);
            for (Test test : tests) {
                if (!runTest(test, parser, player1, player2)) {
                    failed++;
                }
            }
        } finally {
            server.destroy();
        }

        double seconds = (System.nanoTime() - suiteStart) / 1e9;
        System.out.printf("%n%d passed, %d failed (%.1f s)%n", tests.size() - failed, failed, seconds);
        System.exit(failed == 0 ? 0 : 1);
    }

    /** One test: restore the start, then each line in its player's console. Prints PASS / FAIL. */
    private static boolean runTest(Test test, CommandParser parser, NetworkClient player1, NetworkClient player2) {
        long start = System.nanoTime();
        List<String> output = Collections.synchronizedList(new ArrayList<>());
        // Fresh contexts, so no key stays held from the test before.
        ConsoleContext[] consoles = {context(player1, output), context(player2, output)};

        showTitle("Test: " + test.name());

        Line current = null;
        String failure = null;
        try {
            parser.parse("restore start").interpret(consoles[0]);
            for (Line line : test.lines()) {
                current = line;
                parser.parse(line.command()).interpret(consoles[line.player() - 1]);
            }
        } catch (CommandParser.SyntaxError e) {
            failure = "syntax error: " + e.getMessage();
        } catch (CommandFailed e) {
            failure = e.getMessage();
        } catch (RuntimeException e) {
            failure = e.toString();
        }

        double seconds = (System.nanoTime() - start) / 1e9;
        if (windows != null) {
            showTitle((failure == null ? "PASS: " : "FAIL: ") + test.name());
            pause(1000); // a moment to see how the test ended
        }
        System.out.printf("  %s  %-52s %5.1f s%n", failure == null ? "PASS" : "FAIL", test.name(), seconds);
        if (failure != null) {
            String where = current == null ? "restore start" : "line " + current.number() + ": p" + current.player() + " " + current.command();
            System.out.println("        " + where);
            System.out.println("        " + failure);
        }
        return failure == null;
    }

    /** The real game windows, on the runner's own two clients -- side by side, player 1 on the left. */
    private static void openWindows(NetworkClient player1, NetworkClient player2) throws Exception {
        Assets.load();
        SwingUtilities.invokeAndWait(() -> {
            int screenWidth = Toolkit.getDefaultToolkit().getScreenSize().width;
            windows = new GameWindow[] {new GameWindow(player1), new GameWindow(player2)};
            for (int i = 0; i < windows.length; i++) {
                windows[i].setLocation(i * Math.max(0, screenWidth - windows[i].getWidth()), 0);
                windows[i].setVisible(true);
            }
        });
        pause(1500); // let the windows show the level before the first test
    }

    private static void showTitle(String text) {
        if (windows == null) {
            return;
        }
        SwingUtilities.invokeLater(() -> {
            for (int i = 0; i < windows.length; i++) {
                windows[i].setTitle(text + "   (player " + (i + 1) + ")");
            }
        });
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static ConsoleContext context(NetworkClient client, List<String> output) {
        return ConsoleContext.live(client, output::add, () -> { });
    }

    /**
     * "test <name>" starts a test; "p1 <command>" / "p2 <command>" are its lines.
     * "#" starts a comment, blank lines are ignored.
     */
    private static List<Test> parse(List<String> lines) {
        List<Test> tests = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String text = stripComment(lines.get(i)).trim();
            if (text.isEmpty()) {
                continue;
            }
            if (text.startsWith("test ")) {
                tests.add(new Test(text.substring("test ".length()).trim(), new ArrayList<>()));
            } else if ((text.startsWith("p1 ") || text.startsWith("p2 ")) && !tests.isEmpty()) {
                int player = text.charAt(1) - '0';
                tests.get(tests.size() - 1).lines().add(new Line(i + 1, player, text.substring(3).trim()));
            } else {
                throw new IllegalArgumentException("tests file, line " + (i + 1)
                        + ": expected 'test <name>', or 'p1 ...' / 'p2 ...' inside a test, got: " + text);
            }
        }
        return tests;
    }

    private static String stripComment(String line) {
        int hash = line.indexOf('#');
        return hash < 0 ? line : line.substring(0, hash);
    }

    private static List<String> readSuite(String[] args) throws IOException {
        if (args.length > 0) {
            return Files.readAllLines(Path.of(args[0]), StandardCharsets.UTF_8);
        }
        try (InputStream in = GameTestRunner.class.getResourceAsStream("/game-tests.txt")) {
            if (in != null) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
            }
        }
        return Files.readAllLines(Path.of("src/test/resources/game-tests.txt"), StandardCharsets.UTF_8);
    }

    /** The real server, in its own process, with the same classes as this runner. No display needed. */
    private static Process startServer(int port, Path log) throws IOException {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        ProcessBuilder builder = new ProcessBuilder(java, "-Djava.awt.headless=true",
                "-cp", System.getProperty("java.class.path"),
                "lt.escape.labyrinth.server.GameServer", String.valueOf(port));
        builder.redirectErrorStream(true);
        builder.redirectOutput(log.toFile());
        return builder.start();
    }

    /** Connects as the next player, retrying while the server is still starting. */
    private static NetworkClient connect(int port, Process server) throws Exception {
        long deadline = System.currentTimeMillis() + 15_000;
        while (true) {
            try {
                NetworkClient client = new NetworkClient();
                client.connect("localhost", port);
                return client;
            } catch (IOException e) {
                if (!server.isAlive() || System.currentTimeMillis() > deadline) {
                    throw new IllegalStateException("could not connect to the test server", e);
                }
                Thread.sleep(100);
            }
        }
    }

    private static int freePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
