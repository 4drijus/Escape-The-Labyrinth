package lt.escape.labyrinth.client.command;

import lt.escape.labyrinth.client.NetworkClient;

/** Asks the server to open a level picked in the level menu. */
public class SelectLevelCommand implements ICommand {
    private final NetworkClient networkClient;
    private final int levelNumber;

    public SelectLevelCommand(NetworkClient networkClient, int levelNumber) {
        this.networkClient = networkClient;
        this.levelNumber = levelNumber;
    }

    @Override
    public void execute() {
        networkClient.sendSelectLevel(levelNumber);
    }

    @Override
    public void undo() {
        // Opening a level is not undone -- the previous level's progress is gone.
    }
}
