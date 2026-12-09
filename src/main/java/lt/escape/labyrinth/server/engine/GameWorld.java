package lt.escape.labyrinth.server.engine;

import lt.escape.labyrinth.server.Checkpoint;
import lt.escape.labyrinth.server.interactive.InteractiveElementFactory;
import lt.escape.labyrinth.server.level.EasyLevelBuilder;
import lt.escape.labyrinth.server.level.HardLevelBuilder;
import lt.escape.labyrinth.server.level.ILevelBuilder;
import lt.escape.labyrinth.server.level.Level;
import lt.escape.labyrinth.server.level.LevelLayout;
import lt.escape.labyrinth.server.level.MediumLevelBuilder;
import lt.escape.labyrinth.server.level.menu.ILevelEntry;
import lt.escape.labyrinth.server.level.menu.LevelDescriptor;
import lt.escape.labyrinth.server.level.menu.LevelLockedException;
import lt.escape.labyrinth.server.level.menu.LevelMenu;
import lt.escape.labyrinth.shared.LevelMenuEntryState;
import lt.escape.labyrinth.shared.GameState;
import lt.escape.labyrinth.shared.PlayerCommand;
import lt.escape.labyrinth.shared.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * FACADE. The one class the rest of the server talks to.
 *
 * Behind it sit five subsystem classes that all have to be kept in step:
 * LevelSequence, PlayerPhysics, EnemySystem, InteractionSystem and
 * StateMirror. What the façade adds is the knowledge nobody else should
 * need: which subsystem to call, in what order, every tick, and how to swap
 * every one of them over when a level is completed.
 *
 * Clients (GameServer, ClientHandler) use only start(), update(),
 * applyCommand(), requestLevel(), getState() and getLevelNumber(). The subsystem classes are
 * package-private, so they cannot even be referred to from outside this package.
 *
 * It also keeps the Prototype copies: the level template a restart copies,
 * and the checkpoint that SAVE (F5) and LOAD (F9) copy.
 *
 * MEMENTO: Originator. createMemento() packs the whole game into a
 * GameMemento and restore() puts it back; Snapshots keeps them by name.
 */
public class GameWorld {

    private static final double DELTA_TIME_SECONDS = 16.0 / 1000.0;

    private final GameState state;
    private final LevelSequence levels;
    private final PlayerPhysics physics = new PlayerPhysics();
    private final EnemySystem enemies = new EnemySystem();
    private final InteractionSystem interactions = new InteractionSystem();
    private final StateMirror mirror;

    // Prototype: the Level the Director built, kept untouched. The game
    // always plays a copy of it, so restartLevel() can take a fresh one.
    private Level levelTemplate;
    private Level currentLevel;

    // Null until a player saves. Save/load are requested from the
    // ClientHandler threads and done in update(), on the game loop.
    private Checkpoint checkpoint;
    private volatile boolean saveRequested;
    private volatile boolean loadRequested;
    // Level picked in a client's level menu (0 = none). Done in update(), like save/load.
    private volatile int requestedLevel;
    private volatile int requestingPlayer;

    // Work other threads hand to the game loop (see runOnGameLoop), e.g. snapshots.
    private final Queue<Runnable> gameLoopTasks = new ConcurrentLinkedQueue<>();
    private boolean restored; // a restore() since the last update() -- the layout may have changed

    /** The standard game, with the level menu behind proxies. */
    public GameWorld(GameState state, InteractiveElementFactory elementFactory) {
        this(state, elementFactory, LevelMenu.Mode.PROXY);
    }

    /**
     * The standard game: Easy in the cave and on the plains, Medium on the hill, Hard on the tower.
     *
     * @param menuMode PROXY or REAL -- swaps the level menu's ILevelEntry implementation
     */
    public GameWorld(GameState state, InteractiveElementFactory elementFactory, LevelMenu.Mode menuMode) {
        this(state, LevelMenu.create(menuMode, List.of(
                new LevelDescriptor(1, "Cave", "Easy", new EasyLevelBuilder(elementFactory, LevelLayout.cave())),
                new LevelDescriptor(2, "Plains", "Easy", new EasyLevelBuilder(elementFactory, LevelLayout.plains())),
                new LevelDescriptor(3, "Hill", "Medium", new MediumLevelBuilder(elementFactory, LevelLayout.hill())),
                new LevelDescriptor(4, "Tower", "Hard", new HardLevelBuilder(elementFactory, LevelLayout.tower()))
        )));
    }

    /** A custom sequence of levels, each behind a proxy. */
    public GameWorld(GameState state, List<ILevelBuilder> levelBuilders) {
        this(state, LevelMenu.create(LevelMenu.Mode.PROXY, describe(levelBuilders)));
    }

    /** A ready-made level menu. */
    public GameWorld(GameState state, LevelMenu menu) {
        this.state = state;
        this.mirror = new StateMirror(state);
        this.levels = new LevelSequence(menu);
    }

    private static List<LevelDescriptor> describe(List<ILevelBuilder> builders) {
        List<LevelDescriptor> descriptors = new ArrayList<>();
        for (int i = 0; i < builders.size(); i++) {
            descriptors.add(new LevelDescriptor(i + 1, "Level " + (i + 1), "Custom", builders.get(i)));
        }
        return descriptors;
    }

    /** Loads the first level. Call once, before the first update(). */
    public void start() {
        System.out.println("Level menu mode: " + levels.menu().getMode());
        System.out.println("Starting level " + levels.number());
        levelTemplate = levels.current();
        load(levelTemplate.copy());
        publishMenu("");
    }

    /**
     * Advances the whole game by one tick.
     *
     * @return true if the players just finished a level and the next one has
     *         been loaded -- the caller must then resend the level layout to the clients.
     *         Also true after a checkpoint is loaded, since it may be from another level.
     */
    public boolean update() {
        boolean layoutChanged = false;
        if (saveRequested) {
            saveRequested = false;
            saveCheckpoint();
        }
        if (loadRequested) {
            loadRequested = false;
            layoutChanged = loadCheckpoint();
        }
        for (Runnable task; (task = gameLoopTasks.poll()) != null; ) {
            task.run();
        }
        if (restored) {
            restored = false;
            layoutChanged = true;
        }
        int level = requestedLevel;
        if (level > 0) {
            requestedLevel = 0;
            selectLevel(requestingPlayer, level);
            layoutChanged = true; // also resends the menu, e.g. with "level is locked"
        }

        Player player1 = state.getPlayer1();
        Player player2 = state.getPlayer2();
        List<Player> players = List.of(player1, player2);

        physics.update(player1);
        physics.update(player2);
        enemies.update(players, DELTA_TIME_SECONDS);
        interactions.update(players, DELTA_TIME_SECONDS);

        if (!player1.isAlive() || !player2.isAlive()) {
            restartLevel(player1, player2);
            return true;
        }

        mirror.sync(enemies.getEnemies(), enemies.getBullets(), interactions.getDoor());

        // Last on purpose: this replaces everything the other steps just worked on.
        if (interactions.isExitReached(players)) {
            nextLevel();
            return true;
        }
        return layoutChanged;
    }

    /**
     * A player pressed LEFT / RIGHT / STOP / JUMP.
     * SAVE / LOAD only set a flag; update() does them on the game loop thread.
     */
    public void applyCommand(int playerId, PlayerCommand command) {
        if (command == PlayerCommand.SAVE) {
            saveRequested = true;
            return;
        }
        if (command == PlayerCommand.LOAD) {
            loadRequested = true;
            return;
        }

        Player player = state.getPlayer(playerId);
        if (player != null) {
            physics.applyCommand(player, command);
        }
    }

    /**
     * Runs the task at the start of the next update(), on the game loop
     * thread -- for anything that reads or replaces the whole game, like
     * createMemento() and restore().
     */
    public void runOnGameLoop(Runnable task) {
        gameLoopTasks.add(task);
    }

    /**
     * MEMENTO: wide interface. The real memento -- private, so only this
     * class can read the saved state. Remembers which GameWorld made it.
     */
    private static final class Snapshot implements GameMemento {
        private final GameWorld owner;
        private final Checkpoint state;

        private Snapshot(GameWorld owner, Checkpoint state) {
            this.owner = owner;
            this.state = state;
        }
    }

    /** MEMENTO: the whole game as it is right now. Call on the game loop thread. */
    public GameMemento createMemento() {
        return new Snapshot(this, snapshot());
    }

    /** MEMENTO: puts the game back exactly as it was when the memento was made. Call on the game loop thread. */
    public void restore(GameMemento memento) {
        if (!(memento instanceof Snapshot snapshot) || snapshot.owner != this) {
            throw new IllegalArgumentException("this memento was not made by this game");
        }
        Checkpoint saved = snapshot.state.copy(); // the memento can be restored again later
        apply(saved);
        // Unlike F9, a memento restores the moment exactly -- walking speed included.
        state.getPlayer1().setVelocityX(saved.getPlayer1().getVelocityX());
        state.getPlayer2().setVelocityX(saved.getPlayer2().getVelocityX());
        restored = true;
        publishMenu("Snapshot restored"); // the level may have changed
    }

    /**
     * A player picked a level in the level menu. Only sets a request;
     * update() opens it on the game loop thread, through the level's proxy.
     */
    public void requestLevel(int playerId, int levelNumber) {
        requestingPlayer = playerId;
        requestedLevel = levelNumber;
    }

    /** What the clients should be shown. Read-only for callers. */
    public GameState getState() {
        return state;
    }

    /** 1-based number of the level being played. */
    public int getLevelNumber() {
        return levels.number();
    }

    private void nextLevel() {
        System.out.println("Level " + levels.number() + " complete!");
        if (levels.isLast()) {
            System.out.println("All levels complete -- starting again from level 1");
        }
        int finished = levels.number();
        levelTemplate = levels.advance();
        System.out.println("Starting level " + levels.number());
        load(levelTemplate.copy());
        publishMenu("Level " + finished + " complete! Now playing level " + levels.number());
    }

    /** Opens a level chosen in the menu. The proxy may refuse it (locked). */
    private void selectLevel(int playerId, int number) {
        if (number < 1 || number > levels.menu().size()) {
            publishMenu("There is no level " + number);
            return;
        }
        try {
            levelTemplate = levels.jumpTo(number);
        } catch (LevelLockedException e) {
            System.out.println("Player " + playerId + ": " + e.getMessage());
            publishMenu(e.getMessage());
            return;
        }
        System.out.println("Player " + playerId + " opened level " + number + " from the menu");
        state.getPlayer1().resetHealth();
        state.getPlayer2().resetHealth();
        load(levelTemplate.copy());
        publishMenu("Player " + playerId + " opened level " + number + ": " + levels.menu().entry(number).getName());
    }

    /** Copies the menu (through the ILevelEntry interface) into GameState for the clients. */
    private void publishMenu(String message) {
        List<LevelMenuEntryState> rows = new ArrayList<>();
        for (ILevelEntry entry : levels.menu().getEntries()) {
            rows.add(new LevelMenuEntryState(entry.getNumber(), entry.getName(), entry.getDifficulty(),
                    entry.isUnlocked(), entry.isLoaded()));
        }
        state.setLevelMenu(rows, levels.number(), message);
    }

    private void saveCheckpoint() {
        checkpoint = snapshot();
        System.out.println("Checkpoint saved");
    }

    /** Prototype: an independent copy of the whole game right now. */
    private Checkpoint snapshot() {
        return new Checkpoint(levels.number(), currentLevel,
                state.getPlayer1(), state.getPlayer2(), enemies.getBullets()).copy();
    }

    /** @return true if a checkpoint was loaded. */
    private boolean loadCheckpoint() {
        if (checkpoint == null) {
            System.out.println("No checkpoint saved yet");
            return false;
        }
        apply(checkpoint.copy());
        System.out.println("Checkpoint loaded");
        publishMenu("Checkpoint loaded");
        return true;
    }

    /** Plays the saved game from here on -- shared by F9 and restore(). */
    private void apply(Checkpoint saved) {
        if (saved.getLevelNumber() != levels.number()) {
            levelTemplate = levels.jumpTo(saved.getLevelNumber()); // restarts go back to that level's start
        }
        load(saved.getLevel());
        state.getPlayer1().restoreFrom(saved.getPlayer1());
        state.getPlayer2().restoreFrom(saved.getPlayer2());
        enemies.addBullets(saved.getBullets());
        interactions.resumeSwitches(List.of(state.getPlayer1(), state.getPlayer2()));
    }

    /**
     * A player died: rebuild the current level and restore both players' health.
     * Prototype: the level is a fresh copy of the untouched template, not built again.
     */
    private void restartLevel(Player player1, Player player2) {
        System.out.println("A player died -- restarting level " + levels.number());
        player1.resetHealth();
        player2.resetHealth();
        load(levelTemplate.copy());
    }

    /** Hands the new level to every subsystem. */
    private void load(Level level) {
        currentLevel = level;
        physics.load(level);
        enemies.load(level);
        interactions.load(level);
        mirror.publishLevel(level, enemies.getEnemies());
        physics.placeAtStart(level, state.getPlayer1(), state.getPlayer2());
    }
}