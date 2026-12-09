package lt.escape.labyrinth.client.console;

/** INTERPRETER: TerminalExpression. "wait 60" -- lets the game run for that many ticks. */
final class WaitExpression implements Expression {

    private final int ticks;

    WaitExpression(int ticks) {
        this.ticks = ticks;
    }

    @Override
    public void interpret(ConsoleContext context) {
        context.waitTicks(ticks);
    }
}
