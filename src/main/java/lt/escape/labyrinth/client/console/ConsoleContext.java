package lt.escape.labyrinth.client.console;

import lt.escape.labyrinth.client.NetworkClient;
import lt.escape.labyrinth.shared.PlayerCommand;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CancellationException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * INTERPRETER: Context. What the expressions work on -- this client's
 * connection, so every command moves this client's own player -- and
 * where their output goes.
 *
 * Waiting is passed in, so something other than the live console can
 * decide what "wait 60" means. The live console counts the server's ticks.
 */
public final class ConsoleContext {

    private static final int ANSWER_TIMEOUT_SECONDS = 3;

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

    /** The normal console: "wait 60" waits until the server has run 60 ticks. */
    public static ConsoleContext live(NetworkClient client, Consumer<String> output, Runnable clearScreen) {
        return new ConsoleContext(client, output, clearScreen, ticks -> awaitTicks(client, ticks));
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

    /** After a restore the server decides who's walking, so the console's held keys no longer apply. */
    synchronized void forgetHeld() {
        held.clear();
    }

    /**
     * Sends a request and waits for the server's answer that starts with
     * replyPrefix (e.g. "snapshot start "). Used by snapshot / restore.
     */
    String ask(Runnable request, String replyPrefix) {
        BlockingQueue<String> answers = new LinkedBlockingQueue<>();
        Consumer<String> listener = info -> {
            if (info.startsWith(replyPrefix)) {
                answers.add(info);
            }
        };
        client.addInfoListener(listener);
        try {
            request.run();
            String answer = answers.poll(ANSWER_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (answer == null) {
                throw new CommandFailed("no answer from the server");
            }
            return answer;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CancellationException();
        } finally {
            client.removeInfoListener(listener);
        }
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

    private static void awaitTicks(NetworkClient client, int ticks) {
        try {
            client.awaitTicks(ticks);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CancellationException();
        }
    }
}
