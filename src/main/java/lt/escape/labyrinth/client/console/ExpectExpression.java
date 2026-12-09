package lt.escape.labyrinth.client.console;

import lt.escape.labyrinth.client.ClientGameState;
import lt.escape.labyrinth.shared.DoorState;

/**
 * INTERPRETER: TerminalExpression. "expect x > 150", "expect health == 3",
 * "expect level 2", "expect door open" -- checks what this client sees
 * and fails the command (and so the test) when it isn't true.
 */
final class ExpectExpression implements Expression {

    /** What can be checked: a number of this client's player, the level, or the door. */
    enum Subject { X, Y, HEALTH, LEVEL, DOOR }

    private final Subject subject;
    private final String operator; // <, >, <=, >=, ==, != ; for the door "==" open / "!=" open
    private final double expected;

    ExpectExpression(Subject subject, String operator, double expected) {
        this.subject = subject;
        this.operator = operator;
        this.expected = expected;
    }

    @Override
    public void interpret(ConsoleContext context) {
        ClientGameState state = context.client().getGameState();
        if (subject == Subject.DOOR) {
            DoorState door = state.getDoor();
            boolean wantOpen = operator.equals("==");
            if (door == null || door.isOpen() != wantOpen) {
                throw new CommandFailed("expected the door " + (wantOpen ? "open" : "closed")
                        + ", but it is " + (door == null ? "missing" : door.isOpen() ? "open" : "closed"));
            }
            context.print("ok: the door is " + (wantOpen ? "open" : "closed"));
            return;
        }

        double actual = valueOf(subject, state, context.client().getPlayerId());
        String name = subject.name().toLowerCase();
        if (!holds(actual)) {
            throw new CommandFailed("expected " + name + " " + operator + " " + format(expected)
                    + ", but " + name + " is " + format(actual));
        }
        context.print("ok: " + name + " is " + format(actual) + " (" + operator + " " + format(expected) + ")");
    }

    private boolean holds(double actual) {
        return switch (operator) {
            case "<" -> actual < expected;
            case ">" -> actual > expected;
            case "<=" -> actual <= expected;
            case ">=" -> actual >= expected;
            case "==" -> actual == expected;
            case "!=" -> actual != expected;
            default -> throw new IllegalStateException(operator);
        };
    }

    private static double valueOf(Subject subject, ClientGameState state, int me) {
        boolean first = me == 1;
        return switch (subject) {
            case X -> first ? state.getPlayer1X() : state.getPlayer2X();
            case Y -> first ? state.getPlayer1Y() : state.getPlayer2Y();
            case HEALTH -> first ? state.getPlayer1Health() : state.getPlayer2Health();
            case LEVEL -> state.getLevelNumber();
            case DOOR -> throw new IllegalArgumentException("the door isn't a number");
        };
    }

    private static String format(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }
}
