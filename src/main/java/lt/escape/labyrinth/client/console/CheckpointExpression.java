package lt.escape.labyrinth.client.console;

import lt.escape.labyrinth.shared.PlayerCommand;

/** INTERPRETER: TerminalExpression. "save" / "load" -- the same checkpoint as F5 / F9. */
final class CheckpointExpression implements Expression {

    private final PlayerCommand command; // SAVE or LOAD

    CheckpointExpression(PlayerCommand command) {
        this.command = command;
    }

    @Override
    public void interpret(ConsoleContext context) {
        context.send(command);
        // The server decides; with no saved checkpoint a load does nothing.
        context.print(command == PlayerCommand.SAVE ? "checkpoint saved" : "loading the last checkpoint, if there is one");
    }
}
