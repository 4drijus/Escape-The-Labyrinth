package lt.escape.labyrinth.client;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The in-game console under the game: a terminal-style log and a typing
 * line. Each typed line goes to the command handler (GameConsole, the
 * Interpreter's client). Hidden until ` is pressed in the game; ` or Esc
 * closes it again.
 */
public class ConsolePanel extends JPanel {

    public static final int HEIGHT = 170;

    private static final Color BACKGROUND = new Color(0x0C0C0C);
    private static final Color TEXT = new Color(0xCCCCCC);
    private static final Color HINT = new Color(0x7F8C8D);
    private static final Color PROMPT = new Color(0x4EC94E);
    private static final Color ERROR = new Color(0xFF6B6B);
    private static final Font FONT = new Font(Font.MONOSPACED, Font.PLAIN, 13);

    private final JTextPane output = new JTextPane();
    private final JTextField input = new JTextField();
    private final JLabel prompt = new JLabel("> ");

    private final List<String> history = new ArrayList<>();
    private int historyIndex = 0;

    private Consumer<String> commandHandler = line -> { };
    private Runnable onEnter = () -> { };
    private Runnable onClose = () -> { };

    public ConsolePanel() {
        super(new BorderLayout());
        setBackground(BACKGROUND);
        setPreferredSize(new Dimension(0, HEIGHT));
        setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0x333333)));

        output.setEditable(false);
        output.setFocusable(false); // clicks and Tab go to the typing line, not the log
        output.setFont(FONT);
        output.setBackground(BACKGROUND);
        output.setForeground(TEXT);
        output.setMargin(new Insets(6, 10, 6, 10));

        JScrollPane scroll = new JScrollPane(output);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(BACKGROUND);
        scroll.getVerticalScrollBar().setUI(new DarkScrollBar());
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));

        prompt.setFont(FONT.deriveFont(Font.BOLD));
        prompt.setForeground(HINT);

        input.setFont(FONT);
        input.setBackground(BACKGROUND);
        input.setForeground(TEXT);
        input.setCaretColor(PROMPT);
        input.setBorder(BorderFactory.createEmptyBorder());
        input.addActionListener(e -> submit());
        input.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE || isToggleKey(e)) {
                    onClose.run();
                } else if (e.getKeyCode() == KeyEvent.VK_UP) {
                    showHistory(-1);
                } else if (e.getKeyCode() == KeyEvent.VK_DOWN) {
                    showHistory(+1);
                }
            }

            @Override
            public void keyTyped(KeyEvent e) {
                // The ` that opened or closes the console must not end up in the typed text.
                if (e.getKeyChar() == '`' || e.getKeyChar() == '~') {
                    e.consume();
                }
            }
        });
        input.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                prompt.setForeground(PROMPT);
                if (e.getOppositeComponent() != null) {
                    onEnter.run(); // came from the game, not from another window
                }
            }

            @Override
            public void focusLost(FocusEvent e) {
                prompt.setForeground(HINT);
            }
        });

        JPanel inputRow = new JPanel(new BorderLayout());
        inputRow.setBackground(BACKGROUND);
        inputRow.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0x333333)),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        inputRow.add(prompt, BorderLayout.WEST);
        inputRow.add(input, BorderLayout.CENTER);

        add(scroll, BorderLayout.CENTER);
        add(inputRow, BorderLayout.SOUTH);

        append("Console -- 'help' lists the commands, ` or Esc closes it.", HINT);
    }

    public void setCommandHandler(Consumer<String> commandHandler) {
        this.commandHandler = commandHandler;
    }

    /** Runs when the typing line gets focus from the game (e.g. to stop a held movement key). */
    public void setOnEnter(Runnable onEnter) {
        this.onEnter = onEnter;
    }

    /** Runs on ` or Esc in the typing line. */
    public void setOnClose(Runnable onClose) {
        this.onClose = onClose;
    }

    /** The ` key, which opens and closes the console. */
    public static boolean isToggleKey(KeyEvent e) {
        return e.getKeyCode() == KeyEvent.VK_BACK_QUOTE
                || e.getKeyCode() == KeyEvent.VK_DEAD_GRAVE  // ` on layouts where it's a dead key
                || e.getKeyChar() == '`';
    }

    public void focusInput() {
        input.requestFocusInWindow();
    }

    /** Safe to call from any thread. */
    public void print(String line) {
        append(line, TEXT);
    }

    /** Safe to call from any thread. */
    public void error(String line) {
        append(line, ERROR);
    }

    public void clear() {
        SwingUtilities.invokeLater(() -> output.setText(""));
    }

    private void submit() {
        String line = input.getText().trim();
        input.setText("");
        if (line.isEmpty()) {
            return;
        }
        history.add(line);
        historyIndex = history.size();
        append("> " + line, PROMPT);
        commandHandler.accept(line);
    }

    private void showHistory(int step) {
        int index = historyIndex + step;
        if (index < 0 || index > history.size()) {
            return;
        }
        historyIndex = index;
        input.setText(index < history.size() ? history.get(index) : "");
    }

    private void append(String line, Color color) {
        SwingUtilities.invokeLater(() -> {
            StyledDocument document = output.getStyledDocument();
            SimpleAttributeSet style = new SimpleAttributeSet();
            StyleConstants.setForeground(style, color);
            try {
                document.insertString(document.getLength(), line + "\n", style);
            } catch (BadLocationException e) {
                throw new IllegalStateException(e);
            }
            output.setCaretPosition(document.getLength());
        });
    }

    /** A thin dark scrollbar without arrow buttons, so it doesn't stand out against the console. */
    private static final class DarkScrollBar extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = new Color(0x3A3A3A);
            trackColor = BACKGROUND;
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return noButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return noButton();
        }

        private static JButton noButton() {
            JButton button = new JButton();
            button.setPreferredSize(new Dimension(0, 0));
            return button;
        }
    }
}
