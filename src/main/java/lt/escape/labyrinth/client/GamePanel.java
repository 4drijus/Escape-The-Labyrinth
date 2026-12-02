package lt.escape.labyrinth.client;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;

import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.Timer;

import lt.escape.labyrinth.client.effects.BasicPlayerRenderer;
import lt.escape.labyrinth.client.effects.JumpEffect;
import lt.escape.labyrinth.client.effects.NameEffect;
import lt.escape.labyrinth.client.effects.PlayerRenderer;
import lt.escape.labyrinth.client.effects.RunEffect;
import lt.escape.labyrinth.client.effects.TrailEffect;
import lt.escape.labyrinth.client.scene.DecorationFlyweight;
import lt.escape.labyrinth.client.scene.DecorationFlyweightFactory;
import lt.escape.labyrinth.client.scene.DecorationGroup;
import lt.escape.labyrinth.client.scene.DecorationSprite;
import lt.escape.labyrinth.client.scene.SceneDecoration;
import lt.escape.labyrinth.client.validation.NameCharacterHandler;
import lt.escape.labyrinth.client.validation.NameControlCharacterHandler;
import lt.escape.labyrinth.client.validation.NameLengthHandler;
import lt.escape.labyrinth.client.validation.NameReservedWordHandler;
import lt.escape.labyrinth.client.validation.NameValidationHandler;
import lt.escape.labyrinth.shared.BulletState;
import lt.escape.labyrinth.shared.ButtonState;
import lt.escape.labyrinth.shared.DoorState;
import lt.escape.labyrinth.shared.EnemyState;
import lt.escape.labyrinth.shared.ExitState;
import lt.escape.labyrinth.shared.LeverState;
import lt.escape.labyrinth.shared.LiftState;
import lt.escape.labyrinth.shared.PlayerCommand;
import lt.escape.labyrinth.shared.PressurePlateState;
import lt.escape.labyrinth.shared.TileState;
import lt.escape.labyrinth.shared.WallState;

public class GamePanel extends JPanel implements IObserver {

    private final NetworkClient networkClient;
    private final InputHandler inputHandler;
    private final Timer gameTimer;
    private final SceneDecoration decorations = createDecorations();
    private final LevelMenuView levelMenu = new LevelMenuView();
    private final NameValidationHandler nameValidationChain = createNameValidationChain();

    private final PlayerRenderer[] playerRenderers = {
        createPlayerRenderer(),
        createPlayerRenderer()
    };

    private static PlayerRenderer createPlayerRenderer() {
        return new TrailEffect(
                new JumpEffect(
                        new RunEffect(
                                new BasicPlayerRenderer()
                        )
                )
        );
    }

// Movement tracking for the two players.
    private final double[] previousX = new double[2];
    private final double[] previousY = new double[2];
    private final boolean[] positionKnown = new boolean[2];

    private final long[] lastHorizontalMove = new long[2];
    private final long[] lastVerticalMove = new long[2];

    private static final long EFFECT_HOLD_NANOS = 150_000_000L;

    // Reload animation above a turret (see drawReloadDots).
    private static final long RELOAD_DOT_STEP_MS = 200;
    private static final int RELOAD_DOT_SIZE = 6;
    private static final int RELOAD_DOT_GAP = 10;
    private static final Color RELOAD_DOT_COLOR = new Color(255, 230, 120);

    public GamePanel(NetworkClient networkClient) {
        this.networkClient = networkClient;
        setBackground(Color.DARK_GRAY);

        inputHandler = new InputHandler(
                networkClient,
                this::editPlayerName,
                levelMenu
        );
        addKeyListener(inputHandler);
        setFocusable(true);

        // Užregistruojam GamePanel kaip IObserver prie ClientGameState būsenos
        if (networkClient.getGameState() != null) {
            networkClient.getGameState().registerObserver(this);
        }

        gameTimer = new Timer(16, e -> updateGame());
        gameTimer.start();

        requestFocusInWindow();
    }

    // IObserver interfeiso metodas: iškviečiamas automatiškai, kai ClientGameState informuoja apie pokyčius
    @Override
    public void update() {
        repaint();
    }

    private void updateGame() {
        repaint();
    }

    private static SceneDecoration createDecorations() {
        DecorationFlyweightFactory factory = new DecorationFlyweightFactory();
        DecorationFlyweight rock = factory.getRock();

        DecorationGroup leftCluster = new DecorationGroup(
                70, 110,
                new DecorationSprite(rock, 0, 12, 40, 24),
                new DecorationSprite(rock, 35, 20, 25, 15),
                new DecorationSprite(rock, 58, 8, 32, 20)
        );

        DecorationGroup rightCluster = new DecorationGroup(
                650, 150,
                new DecorationSprite(rock, 0, 10, 35, 21),
                new DecorationSprite(rock, 30, 18, 22, 13),
                new DecorationSprite(rock, 50, 0, 45, 27)
        );

        DecorationGroup root = new DecorationGroup(0, 0);

        root.add(leftCluster);
        root.add(rightCluster);

        SceneDecoration singleRock
                = new DecorationSprite(rock, 420, 90, 28, 17);

        root.add(singleRock);
        //root.remove(singleRock);
        //leftCluster.setPosition(170, 110);

        System.out.println(
                "Same flyweight: " + (rock == factory.getRock())
        );

        System.out.println(
                "Cached flyweights: " + factory.getCachedCount()
        );
        return root;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        decorations.draw(g, 0, 0);// Composite: draw the entire decoration tree
        ClientGameState state = networkClient.getGameState();

        // Walls -- drawn first, as solid blocking geometry.
        g.setColor(new Color(88, 53, 8));
        for (WallState wall : state.getWalls()) {
            g.fillRect((int) wall.getX(), (int) wall.getY(), (int) wall.getWidth(), (int) wall.getHeight());
        }

        // Lifts -- moving platforms, solid like walls.
        g.setColor(new Color(120, 120, 140));
        for (LiftState lift : state.getLifts()) {
            g.fillRect((int) lift.getX(), (int) lift.getY(), (int) lift.getWidth(), (int) lift.getHeight());
        }

        // Tiles -- puddles and bushes, colored by type until real sprites exist.
        for (TileState tile : state.getTiles()) {
            g.setColor(colorFor(tile));
            g.fillRect((int) tile.getX(), (int) tile.getY(), (int) tile.getWidth(), (int) tile.getHeight());
        }

        // Pressure plate -- thin strip, only drawn if this level has one.
        PressurePlateState plate = state.getPressurePlate();
        if (plate != null) {
            g.setColor(new Color(170, 170, 170));
            g.fillRect((int) plate.getX(), (int) plate.getY(), (int) plate.getWidth(), (int) plate.getHeight());
        }

        // Button
        ButtonState button = state.getButton();
        if (button != null) {
            g.setColor(new Color(255, 236, 1));
            g.fillRect((int) button.getX(), (int) button.getY(), (int) button.getWidth(), (int) button.getHeight());
        }

        // Lever -- a base with a handle: tilted right and green when pulled, left and red when not.
        LeverState lever = state.getLever();
        if (lever != null) {
            int x = (int) lever.getX();
            int y = (int) lever.getY();
            int w = (int) lever.getWidth();
            int h = (int) lever.getHeight();
            g.setColor(new Color(110, 110, 110));
            g.fillRect(x, y + h / 2, w, h / 2);
            g.setColor(lever.isOn() ? new Color(26, 155, 127) : new Color(200, 60, 40));
            g.drawLine(x + w / 2, y + h / 2, lever.isOn() ? x + w : x, y - h / 2);
        }

        // Door -- solid while closed; outline-only once open, since the
        // player can walk through it at that point.
        DoorState door = state.getDoor();
        if (door != null) {
            if (door.isOpen()) {
                g.setColor(new Color(255, 255, 255));
                g.drawRect((int) door.getX(), (int) door.getY(), (int) door.getWidth(), (int) door.getHeight());
            } else {
                g.setColor(new Color(0, 0, 0));
                g.fillRect((int) door.getX(), (int) door.getY(), (int) door.getWidth(), (int) door.getHeight());
            }
        }

        // Exit zone -- outlined only, so players standing in it stay visible.
        ExitState exit = state.getExit();
        if (exit != null) {
            g.setColor(new Color(26, 155, 127));
            g.drawRect((int) exit.getX(), (int) exit.getY(), (int) exit.getWidth(), (int) exit.getHeight());
        }

        // Enemies -- a reloading turret gets three dots above it.
        for (EnemyState enemy : state.getEnemies()) {
            Image sprite = Assets.getEnemySprite(enemy.getType());
            g.drawImage(sprite, (int) enemy.getX(), (int) enemy.getY(), this);
            if (enemy.isReloading()) {
                int centerX = (int) enemy.getX() + sprite.getWidth(this) / 2;
                int dotsY = enemy.getY() >= 12 ? (int) enemy.getY() - 10 : (int) enemy.getY() + sprite.getHeight(this) + 4;
                drawReloadDots(g, centerX, dotsY, System.currentTimeMillis());
            }
        }

        // Bullets
        for (BulletState bullet : state.getBullets()) {
            Image sprite = Assets.getBulletSprite(bullet.getType());
            g.drawImage(sprite, (int) bullet.getX(), (int) bullet.getY(), this);
        }

        // Player 1
        drawPlayer(
                g, 0, Assets.getPlayerBlueSprite(),
                state.getPlayer1X(), state.getPlayer1Y()
        );

        // Player 2
        drawPlayer(
                g, 1, Assets.getPlayerRedSprite(),
                state.getPlayer2X(), state.getPlayer2Y()
        );
        drawHealth(g, "P1", state.getPlayer1Health(), 10, new Color(80, 140, 255));
        drawHealth(g, "P2", state.getPlayer2Health(), getWidth() - 110, new Color(255, 90, 90));

        // Level menu overlay (Proxy pattern on the server decides what is locked/loaded).
        levelMenu.draw(g, state, getWidth(), getHeight());
    }

    /**
     * Reload animation: three dots, one filled, the filled one moving along
     * every RELOAD_DOT_STEP_MS -- • ○ ○ -> ○ • ○ -> ○ ○ • -> • ○ ○ ...
     * (centerX, y) is the middle of the row's top edge.
     */
    static void drawReloadDots(Graphics g, int centerX, int y, long timeMillis) {
        int active = (int) ((timeMillis / RELOAD_DOT_STEP_MS) % 3);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(RELOAD_DOT_COLOR);
            int left = centerX - RELOAD_DOT_GAP - RELOAD_DOT_SIZE / 2;
            for (int i = 0; i < 3; i++) {
                int x = left + i * RELOAD_DOT_GAP;
                if (i == active) {
                    g2.fillOval(x, y, RELOAD_DOT_SIZE, RELOAD_DOT_SIZE);
                } else {
                    g2.drawOval(x, y, RELOAD_DOT_SIZE - 1, RELOAD_DOT_SIZE - 1);
                }
            }
        } finally {
            g2.dispose();
        }
    }

    private void drawHealth(Graphics g, String label, int health, int x, Color color) {
        g.setColor(color);
        g.drawString(label, x, 20);
        for (int i = 0; i < health; i++) {
            g.fillRect(x + 25 + i * 20, 8, 14, 14);
        }
    }

    private void drawPlayer(
            Graphics g, int index, Image sprite, double x, double y
    ) {
        long now = System.nanoTime();

        if (positionKnown[index]) {
            if (Math.abs(x - previousX[index]) > 0.1) {
                lastHorizontalMove[index] = now;
            }

            if (Math.abs(y - previousY[index]) > 0.1) {
                lastVerticalMove[index] = now;
            }
        }

        previousX[index] = x;
        previousY[index] = y;
        positionKnown[index] = true;

        boolean moving = lastHorizontalMove[index] != 0
                && now - lastHorizontalMove[index] < EFFECT_HOLD_NANOS;

        boolean jumping = lastVerticalMove[index] != 0
                && now - lastVerticalMove[index] < EFFECT_HOLD_NANOS;

        playerRenderers[index].draw(
                g, sprite, (int) x, (int) y, moving, jumping
        );
    }

    private void editPlayerName() {
        int index = networkClient.getPlayerId() - 1;

        if (index < 0 || index >= playerRenderers.length) {
            return;
        }

        // Stop movement before the dialog takes keyboard focus.
        networkClient.sendCommand(PlayerCommand.STOP);

        String enteredName = JOptionPane.showInputDialog(
                this,
                "Enter your name. Leave empty to remove it:",
                "Player name",
                JOptionPane.PLAIN_MESSAGE
        );

        requestFocusInWindow();

        // Cancel keeps the current renderer unchanged.
        if (enteredName == null) {
            return;
        }

        String name = enteredName.strip();

        // Empty input removes the name; non-empty input is validated.
        if (!name.isEmpty()) {
            String error = nameValidationChain.validate(name);

            if (error != null) {
                JOptionPane.showMessageDialog(
                        this,
                        error,
                        "Invalid name",
                        JOptionPane.WARNING_MESSAGE
                );

                requestFocusInWindow();
                return;
            }
        }

        PlayerRenderer current = playerRenderers[index];

        // Remove the previous name layer before replacing it.
        if (current instanceof NameEffect nameEffect) {
            current = nameEffect.unwrap();
        }

        if (name.isEmpty()) {
            playerRenderers[index] = current;
        } else {
            // Add a new decorator object at runtime.
            playerRenderers[index] = new NameEffect(current, name);
        }

        repaint();
    }

    private static NameValidationHandler createNameValidationChain() {
        NameValidationHandler first = new NameLengthHandler();

        first
                .setNext(new NameControlCharacterHandler())
                .setNext(new NameCharacterHandler())
                .setNext(new NameReservedWordHandler());

        return first;
    }

    private Color colorFor(TileState tile) {
        switch (tile.getType()) {
            case BLUE_PUDDLE:
                return new Color(60, 120, 220, 180);
            case RED_PUDDLE:
                return new Color(220, 80, 60, 180);
            case BLACK_PUDDLE:
                return new Color(46, 45, 45, 200);
            case BUSH:
                return new Color(40, 120, 40);
            default:
                return new Color(71, 8, 88); // obviously-wrong color if a TileType is ever missed here
        }
    }

}
