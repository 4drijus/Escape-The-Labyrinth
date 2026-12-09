package lt.escape.labyrinth.client.console;

import lt.escape.labyrinth.client.NetworkClient;

import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.function.Consumer;

/**
 * INTERPRETER: Client. Gets each line typed into this client's console,
 * has CommandParser build its expression tree, and interprets it.
 * Each line runs on its own thread -- see "In-game console" in README.md.
 */
public final class GameConsole {

    private final CommandParser parser = new CommandParser();
    private final ConsoleContext context;
    private final Consumer<String> output;
    private final Consumer<String> errors;
    private final ExecutorService runner = Executors.newCachedThreadPool(task -> {
        Thread thread = new Thread(task, "console-script");
        thread.setDaemon(true);
        return thread;
    });
    private final Set<FutureTask<Void>> running = ConcurrentHashMap.newKeySet();

    public GameConsole(NetworkClient client, Consumer<String> output, Consumer<String> errors, Runnable clearScreen) {
        this.output = output;
        this.errors = errors;
        this.context = ConsoleContext.live(client, output, clearScreen);
    }

    /** One typed line. */
    public void execute(String line) {
        if (line.trim().equalsIgnoreCase("cancel")) {
            cancelAll();
            return;
        }

        Expression script;
        try {
            script = parser.parse(line);
        } catch (CommandParser.SyntaxError e) {
            errors.accept(e.getMessage());
            return;
        }

        FutureTask<Void> task = new FutureTask<>(() -> run(script), null) {
            @Override
            protected void done() {
                running.remove(this);
            }
        };
        running.add(task);
        runner.execute(task);
    }

    private void run(Expression script) {
        try {
            script.interpret(context);
        } catch (CancellationException e) {
            // cancelAll() already reported it
        } catch (CommandFailed e) {
            errors.accept(e.getMessage());
        } catch (RuntimeException e) {
            errors.accept("error: " + e);
        }
    }

    private void cancelAll() {
        int count = running.size();
        for (FutureTask<Void> task : running) {
            task.cancel(true);
        }
        // Also lets go of a "+right" that's still held, and of a cancelled "right 100" that never got to its -right.
        releaseAll();
        output.accept(count == 0 ? "nothing running -- your player is stopped"
                : "cancelled " + count + (count == 1 ? " command" : " commands"));
    }

    /** Lets go of every direction held with "+left" / "+right" and stops the player. */
    public void releaseAll() {
        context.releaseAll();
    }
}
