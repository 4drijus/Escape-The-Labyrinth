package lt.escape.labyrinth.client.console;

import lt.escape.labyrinth.client.ClientGameState;
import lt.escape.labyrinth.shared.DoorState;

/** INTERPRETER: TerminalExpression. "status" -- where you and the other player are, and the door. */
final class StatusExpression implements Expression {

    @Override
    public void interpret(ConsoleContext context) {
        ClientGameState state = context.client().getGameState();
        int me = context.client().getPlayerId();
        int other = me == 1 ? 2 : 1;

        context.print("level  " + state.getLevelNumber());
        context.print(describe("you  ", me, state));
        context.print(describe("other", other, state));

        DoorState door = state.getDoor();
        if (door != null) {
            context.print("door   " + (door.isOpen() ? "open" : "closed"));
        }
    }

    private static String describe(String who, int playerId, ClientGameState state) {
        boolean first = playerId == 1;
        return String.format("%s  player %d at (%.0f, %.0f)  health %d", who, playerId,
                first ? state.getPlayer1X() : state.getPlayer2X(),
                first ? state.getPlayer1Y() : state.getPlayer2Y(),
                first ? state.getPlayer1Health() : state.getPlayer2Health());
    }
}
