package lt.escape.labyrinth.client;

import java.awt.BorderLayout;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.JFrame;

import lt.escape.labyrinth.client.console.GameConsole;

public class GameWindow extends JFrame {
    private static final int WIDTH = 1000;
    private static final int GAME_HEIGHT = 600;

    private final GamePanel gamePanel;
    private final ConsolePanel console = new ConsolePanel();

    public GameWindow(NetworkClient networkClient) {
        setTitle("Escape the Labyrinth");
        setSize(WIDTH, GAME_HEIGHT);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        setLocationRelativeTo(null);

        gamePanel = new GamePanel(networkClient);

        // Interpreter: commands typed into this window's console drive this client's own player.
        GameConsole interpreter = new GameConsole(networkClient, console::print, console::error, console::clear);
        console.setCommandHandler(interpreter::execute);

        // ` in the game opens the console; ` or Esc in the console closes it again.
        gamePanel.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (ConsolePanel.isToggleKey(e)) {
                    setConsoleOpen(true);
                }
            }
        });
        console.setOnClose(() -> setConsoleOpen(false));
        // A click on the game while the console is open goes back to playing, console stays open.
        gamePanel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                gamePanel.requestFocusInWindow();
            }
        });
        // Once the console has focus, a held A / D key's release never reaches the game -- stop first.
        console.setOnEnter(interpreter::releaseAll);

        console.setVisible(false);
        add(gamePanel, BorderLayout.CENTER);
        add(console, BorderLayout.SOUTH);
    }

    /** The console sits under the game, so the window grows by its height while it's open. */
    private void setConsoleOpen(boolean open) {
        console.setVisible(open);
        setSize(WIDTH, GAME_HEIGHT + (open ? ConsolePanel.HEIGHT : 0));
        revalidate();
        if (open) {
            console.focusInput();
        } else {
            gamePanel.requestFocusInWindow();
        }
    }
}
