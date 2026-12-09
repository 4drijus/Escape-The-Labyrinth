package lt.escape.labyrinth.client.console;

import lt.escape.labyrinth.shared.PlayerCommand;

/** INTERPRETER: TerminalExpression. "+left", "+right", "+jump" -- like pressing that key down (CS:GO style). */
final class PressExpression implements Expression {

    private final PlayerCommand button; // LEFT, RIGHT or JUMP

    PressExpression(PlayerCommand button) {
        this.button = button;
    }

    @Override
    public void interpret(ConsoleContext context) {
        context.press(button);
    }
}
