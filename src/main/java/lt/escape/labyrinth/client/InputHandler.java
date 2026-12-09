package lt.escape.labyrinth.client;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.Stack;

import lt.escape.labyrinth.client.command.ICommand;
import lt.escape.labyrinth.client.command.JumpCommand;
import lt.escape.labyrinth.client.command.LoadCommand;
import lt.escape.labyrinth.client.command.MoveLeftCommand;
import lt.escape.labyrinth.client.command.MoveRightCommand;
import lt.escape.labyrinth.client.command.SaveCommand;
import lt.escape.labyrinth.client.command.SelectLevelCommand;
import lt.escape.labyrinth.client.command.StopCommand;

public class InputHandler implements KeyListener {
    private final NetworkClient networkClient;
    private final Stack<ICommand> commandHistory = new Stack<>();
    private final Runnable editNameAction;
    private final LevelMenuView levelMenu;

    public InputHandler(
            NetworkClient networkClient,
            Runnable editNameAction,
            LevelMenuView levelMenu
    ) {
        this.networkClient = networkClient;
        this.editNameAction = editNameAction;
        this.levelMenu = levelMenu;
       // System.out.println("NEW InputHandler loaded");
    }

    private void executeCommand(ICommand command) {
        command.execute();
        commandHistory.push(command);
    }

    public void undoLastCommand() {
        if (!commandHistory.isEmpty()) {
            ICommand lastCommand = commandHistory.pop();
            lastCommand.undo();
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (levelMenu.isOpen()) {
            handleMenuKey(e);
            return;
        }

        switch (e.getKeyCode()) {
            case KeyEvent.VK_M -> {
                executeCommand(new StopCommand(networkClient)); // don't keep running behind the menu
                levelMenu.open(networkClient.getGameState());
            }
            case KeyEvent.VK_A ->
                executeCommand(new MoveLeftCommand(networkClient));
            case KeyEvent.VK_D ->
                executeCommand(new MoveRightCommand(networkClient));
            case KeyEvent.VK_SPACE ->
                executeCommand(new JumpCommand(networkClient));
            case KeyEvent.VK_Z ->
                undoLastCommand(); // atšaukia paskutinę komandą
            case KeyEvent.VK_F5 ->
                executeCommand(new SaveCommand(networkClient));
            case KeyEvent.VK_F9 ->
                executeCommand(new LoadCommand(networkClient));
        }
    }

    /** While the level menu is open, keys drive the menu instead of the player. */
    private void handleMenuKey(KeyEvent e) {
        int entries = networkClient.getGameState().getLevelMenu().size();
        int code = e.getKeyCode();
        switch (code) {
            case KeyEvent.VK_M, KeyEvent.VK_ESCAPE -> levelMenu.close();
            case KeyEvent.VK_W, KeyEvent.VK_UP -> levelMenu.moveSelection(-1, entries);
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> levelMenu.moveSelection(1, entries);
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> selectLevel(levelMenu.getSelectedLevel());
            default -> {
                if (code >= KeyEvent.VK_1 && code <= KeyEvent.VK_9) {
                    selectLevel(code - KeyEvent.VK_0);
                } else if (code >= KeyEvent.VK_NUMPAD1 && code <= KeyEvent.VK_NUMPAD9) {
                    selectLevel(code - KeyEvent.VK_NUMPAD0);
                }
            }
        }
    }

    private void selectLevel(int levelNumber) {
        executeCommand(new SelectLevelCommand(networkClient, levelNumber));
        levelMenu.close(); // if it was locked, the server's message says so
    }

    @Override
    public void keyReleased(KeyEvent e) {
        if (levelMenu.isOpen()) {
            return;
        }
        System.out.println("KEY RELEASED: " + e.getKeyCode());
        if (e.getKeyCode() == KeyEvent.VK_A
                || e.getKeyCode() == KeyEvent.VK_D) {
            executeCommand(new StopCommand(networkClient));
        }

        if (e.getKeyCode() == KeyEvent.VK_N) {
            editNameAction.run();
        }
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }
}
