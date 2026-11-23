package lt.escape.labyrinth.client.console;

import lt.escape.labyrinth.shared.PlayerCommand;

/** INTERPRETER: TerminalExpression. "-left", "-right", "-jump" -- like letting that key go (CS:GO style). */
final class ReleaseExpression implements Expression {

    private final PlayerCommand button; // LEFT, RIGHT or JUMP

    ReleaseExpression(PlayerCommand button) {
        this.button = button;
    }

    @Override
    public void interpret(ConsoleContext context) {
        context.release(button);
    }
}
