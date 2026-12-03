package lt.escape.labyrinth.shared;

public final class StateManager {
    private static final StateManager INSTANCE = new StateManager();

    private StateManager() {
    }

    public static StateManager getInstance() {
        return INSTANCE;
    }

    public void handleCommand(Player player, PlayerCommand command) {
        synchronized (player) {
            if (!player.getMovementState().isAllowed(command)) {
                return;
            }

            player.applyAcceptedCommand(command);
            updateState(player);
        }
    }

    public void updateAfterPhysics(Player player) {
        synchronized (player) {
            updateState(player);
        }
    }

    private void updateState(Player player) {
        player.setMovementState(nextState(player));
    }

    private MovementState nextState(Player player) {
        if (player.isOnGround()) {
            return player.getVelocityX() == 0
                    ? IdleState.INSTANCE
                    : RunningState.INSTANCE;
        }
        return player.getVelocityY() < 0
                ? RisingState.INSTANCE
                : FallingState.INSTANCE;
    }
}
