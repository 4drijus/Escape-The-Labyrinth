package lt.escape.labyrinth.client.console;

/** INTERPRETER: TerminalExpression. "clear" -- empties the console. */
final class ClearExpression implements Expression {

    @Override
    public void interpret(ConsoleContext context) {
        context.clear();
    }
}
