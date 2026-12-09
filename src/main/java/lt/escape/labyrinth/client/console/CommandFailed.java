package lt.escape.labyrinth.client.console;

/**
 * A command ran but didn't get what it needed: an "expect" that isn't
 * true, or a "restore" of a snapshot that doesn't exist. The console shows
 * the message in red; the test runner counts it as a failed test.
 */
public final class CommandFailed extends RuntimeException {
    CommandFailed(String message) {
        super(message);
    }
}
