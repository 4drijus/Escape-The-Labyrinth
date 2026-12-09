package lt.escape.labyrinth.client;

import lt.escape.labyrinth.shared.LevelMenuEntryState;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;

/**
 * The level menu overlay (open/close with M). It only shows what the server
 * sends: which levels exist, which are unlocked and which have already been
 * built. Locks are enforced by the server's LevelEntryProxy, so picking a
 * locked level here just gets a "locked" message back.
 */
public class LevelMenuView {

    private static final long MESSAGE_MILLIS = 4000;

    private static final Color BACKDROP = new Color(0, 0, 0, 170);
    private static final Color PANEL = new Color(35, 30, 28);
    private static final Color BORDER = new Color(150, 110, 50);
    private static final Color SELECTED = new Color(88, 53, 8);
    private static final Color TEXT = new Color(235, 225, 205);
    private static final Color MUTED = new Color(150, 140, 125);
    private static final Color ACCENT = new Color(26, 155, 127);
    private static final Color LOCKED = new Color(200, 80, 60);

    private boolean open;
    private int selectedIndex;

    public boolean isOpen() {
        return open;
    }

    public void toggle(ClientGameState state) {
        if (open) {
            close();
        } else {
            open(state);
        }
    }

    public void open(ClientGameState state) {
        open = true;
        selectedIndex = Math.max(0, state.getCurrentLevelNumber() - 1);
    }

    public void close() {
        open = false;
    }

    public void moveSelection(int delta, int entryCount) {
        if (entryCount == 0) {
            return;
        }
        selectedIndex = Math.floorMod(selectedIndex + delta, entryCount);
    }

    /** 1-based level number of the highlighted row. */
    public int getSelectedLevel() {
        return selectedIndex + 1;
    }

    public void draw(Graphics g, ClientGameState state, int width, int height) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        String message = state.getMenuMessage(MESSAGE_MILLIS);

        if (!open) {
            g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            g2.setColor(MUTED);
            g2.drawString("Level " + state.getCurrentLevelNumber() + "   [M] levels", width / 2 - 50, 20);
            if (!message.isEmpty()) {
                drawToast(g2, message, width);
            }
            g2.dispose();
            return;
        }

        List<LevelMenuEntryState> rows = state.getLevelMenu();
        selectedIndex = rows.isEmpty() ? 0 : Math.min(selectedIndex, rows.size() - 1);

        g2.setColor(BACKDROP);
        g2.fillRect(0, 0, width, height);

        int panelWidth = 420;
        int rowHeight = 46;
        int panelHeight = 64 + Math.max(1, rows.size()) * rowHeight + 44;
        int px = (width - panelWidth) / 2;
        int py = Math.max(20, (height - panelHeight) / 2 - 20);

        g2.setColor(PANEL);
        g2.fillRoundRect(px, py, panelWidth, panelHeight, 14, 14);
        g2.setColor(BORDER);
        g2.setStroke(new BasicStroke(2));
        g2.drawRoundRect(px, py, panelWidth, panelHeight, 14, 14);

        g2.setColor(TEXT);
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        drawCentered(g2, "Select level", px, panelWidth, py + 38);

        int y = py + 64;
        if (rows.isEmpty()) {
            g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
            g2.setColor(MUTED);
            drawCentered(g2, "Waiting for the server...", px, panelWidth, y + 28);
        }

        for (int i = 0; i < rows.size(); i++) {
            LevelMenuEntryState row = rows.get(i);
            int rowY = y + i * rowHeight;
            boolean selected = i == selectedIndex;
            boolean current = row.number() == state.getCurrentLevelNumber();

            if (selected) {
                g2.setColor(SELECTED);
                g2.fillRoundRect(px + 16, rowY, panelWidth - 32, rowHeight - 6, 8, 8);
            }

            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
            g2.setColor(row.unlocked() ? TEXT : MUTED);
            g2.drawString(row.number() + ".  " + row.name(), px + 30, rowY + 19);

            g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            g2.setColor(MUTED);
            String detail = row.difficulty() + "  ·  " + (row.loaded() ? "loaded" : "not loaded yet");
            g2.drawString(detail, px + 50, rowY + 35);

            String status;
            Color statusColor;
            if (!row.unlocked()) {
                status = "LOCKED";
                statusColor = LOCKED;
            } else if (current) {
                status = "PLAYING";
                statusColor = ACCENT;
            } else {
                status = "OPEN";
                statusColor = TEXT;
            }
            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
            g2.setColor(statusColor);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(status, px + panelWidth - 34 - fm.stringWidth(status), rowY + 26);
        }

        g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        g2.setColor(MUTED);
        drawCentered(g2, "W/S or arrows: choose   Enter or 1-9: open   M/Esc: close",
                px, panelWidth, py + panelHeight - 18);

        if (!message.isEmpty()) {
            drawToast(g2, message, width);
        }
        g2.dispose();
    }

    private static void drawToast(Graphics2D g2, String message, int width) {
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        FontMetrics fm = g2.getFontMetrics();
        int w = fm.stringWidth(message) + 24;
        int x = (width - w) / 2;
        int y = 34;
        g2.setColor(new Color(0, 0, 0, 200));
        g2.fillRoundRect(x, y, w, 26, 10, 10);
        g2.setColor(message.contains("locked") ? LOCKED : TEXT);
        g2.drawString(message, x + 12, y + 18);
    }

    private static void drawCentered(Graphics2D g2, String text, int x, int width, int baseline) {
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, x + (width - fm.stringWidth(text)) / 2, baseline);
    }
}
