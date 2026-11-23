package lt.escape.labyrinth.client.console;

import lt.escape.labyrinth.client.NetworkClient;
import lt.escape.labyrinth.shared.PlayerCommand;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * INTERPRETER: Context. What the expressions work on -- this client's
 * connection, so every command moves this client's own player -- and
 * where their output goes.
 *
 * Waiting is passed in, so something other than the live console (a test
 * runner, say) can decide what "wait 60" means.
 */
public final class ConsoleContext {

    /** Same frame time as the server's game loop. */
    private static final long TICK_MILLIS = 16;

    private final NetworkClient client;
    private final Consumer<String> output;
    private final Runnable clearScreen;
    private final IntConsumer waitTicks;

    // Directions held down with "+left" / "+right", oldest first. Guarded by this.
    private final List<PlayerCommand> held = new ArrayList<>();

    public ConsoleContext(NetworkClient client, Consumer<String> output, Runnable clearScreen, IntConsumer waitTicks) {
        this.client = client;
        this.output = output;
        this.clearScreen = clearScreen;
        this.waitTicks = waitTicks;
    }

    /** For the in-game console: waiting means sleeping while the server's game loop runs. */
    public static ConsoleContext live(NetworkClient client, Consumer<String> output, Runnable clearScreen) {
        return new ConsoleContext(client, output, clearScreen, ConsoleContext::sleepTicks);
    }

    NetworkClient client() {
        return client;
    }

    /** The same message a key press sends. */
    void send(PlayerCommand command) {
        client.sendCommand(command);
    }

    /** "+left" / "+right" / "+jump". A direction stays held until it's released. */
    synchronized void press(PlayerCommand button) {
        if (button == PlayerCommand.LEFT || button == PlayerCommand.RIGHT) {
            held.remove(button);
            held.add(button); // the newest held direction wins, like with real keys
        }
        send(button);
    }

    /** "-left" / "-right": walk the other way if that's still held, otherwise stop. "-jump" does nothing. */
    synchronized void release(PlayerCommand button) {
        if (!held.remove(button)) {
            return;
        }
        send(held.isEmpty() ? PlayerCommand.STOP : held.get(held.size() - 1));
    }

    /** Lets go of everything, e.g. after "cancel". */
    synchronized void releaseAll() {
        held.clear();
        send(PlayerCommand.STOP);
    }

    void waitTicks(int ticks) {
        waitTicks.accept(ticks);
    }

    void print(String line) {
        output.accept(line);
    }

    void clear() {
        clearScreen.run();
    }

    /** Ends the script early once the console's "cancel" has interrupted it. */
    void checkCancelled() {
        if (Thread.currentThread().isInterrupted()) {
            throw new CancellationException();
        }
    }

    private static void sleepTicks(int ticks) {
        try {
            Thread.sleep(ticks * TICK_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CancellationException();
        }
    }
}
