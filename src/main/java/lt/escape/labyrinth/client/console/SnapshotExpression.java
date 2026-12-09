package lt.escape.labyrinth.client.console;

/**
 * INTERPRETER: TerminalExpression. "snapshot start" -- the server saves the
 * whole game under that name (a Memento). Waits until it's actually saved.
 */
final class SnapshotExpression implements Expression {

    private final String name;

    SnapshotExpression(String name) {
        this.name = name;
    }

    @Override
    public void interpret(ConsoleContext context) {
        context.print(context.ask(() -> context.client().requestSnapshot(name), "snapshot " + name + " "));
    }
}
