package lt.escape.labyrinth.client.console;

/**
 * INTERPRETER: TerminalExpression. "restore start" -- the server puts the
 * whole game back to that snapshot (its Memento). Waits until it's done
 * and the restored game has reached this client.
 */
final class RestoreExpression implements Expression {

    /** The update after the restore has to arrive before "expect" can look at it. */
    private static final int SETTLE_TICKS = 3;

    private final String name;

    RestoreExpression(String name) {
        this.name = name;
    }

    @Override
    public void interpret(ConsoleContext context) {
        String answer = context.ask(() -> context.client().requestRestore(name), "restore " + name + " ");
        if (answer.contains("failed")) {
            throw new CommandFailed(answer);
        }
        context.forgetHeld();
        context.waitTicks(SETTLE_TICKS);
        context.print(answer);
    }
}
