# Escape the Labyrinth

2D online co-op platform game created in Java

Escape the labyrinth is a two-player co-op 2D platform puzzle game in which both players must cooperate and coordinate in order to overcome the puzzles and obstacles in the level. The main emphasis of the game is on exploring the level's environment, manipulating objects (sliding objects, pressing buttons or pressure plates, etc.), and cooperation between players.

Players in a level can be separated into different rooms or parts of the platform. In order to progress and pass the level, it is not enough for only one player to be involved. One player can activate a pressure plate, open a door, or change the environment on the other player's side. The other player can simultaneously use a new opportunity to reach a new location, move an object, or perform another action that allows the first player to continue their journey.

One of the main game mechanics is interactive environmental objects. Players will be able to push blocks, use them to climb where they normally could not, move them onto pressure plates, and otherwise use them to solve various puzzles. The level structure will be designed in such a way that players are forced to communicate and coordinate their actions, because some tasks will not be possible for a player to complete without the involvement of another player.

The game will be developed in the Java programming language, without using any game engines or frameworks. This will allow us to create the main game components ourselves and pay more attention to object-oriented design and software system architecture.

The game will be implemented in a network (Client1-Server-Client2). Each player will play the game on a separate computer, and the principle of client-server architecture will be used to synchronize states. The server will be responsible for the main game state and its update, while the clients will only transmit the actions performed by the players and receive the updated game state. (I think we will make connections with sockets. The game state can also be related to this: If 2 sockets are connected, then all is well, the game is unpaused, if only one: paused)

The main goal of this project is to create a simple and clear co-op game system and apply object-oriented programming principles and design patterns to it. When designing the system, we will aim to distribute responsibilities between individual classes and components, try to reduce their mutual dependencies and ensure that the game's functionality can be easily expanded as needed.

Number of lives: 3 lives for each player. If one of the players loses all lives, the game stops.


## Technology
- Java 21
- Maven
- TCP sockets
- Swing/AWT
- Git/GitHub

## Player movement states

`Player` checks each movement command against its current `MovementState` and
executes commands allowed by that state. The concrete states only define which
commands are allowed. A shared `StateManager` selects the next state from the
player's grounded status and velocity after commands and physics updates.
`PlayerPhysics` still applies gravity and resolves collisions. Checkpoints
retain movement data, and restoration recalculates the movement state.

The dependency-free movement test can be run with JDK 21 or newer in
PowerShell from the project root:

```powershell
New-Item -ItemType Directory -Force target\movement-tests | Out-Null
$sources = Get-ChildItem src\main\java -Recurse -Filter *.java
javac --release 21 -d target\movement-tests $sources.FullName src\test\java\lt\escape\labyrinth\server\engine\PlayerMovementStateTest.java
if ($LASTEXITCODE -eq 0) { java -cp target\movement-tests lt.escape.labyrinth.server.engine.PlayerMovementStateTest }
```

This standalone test is not automatically run by `mvn test`.


## Level menu (Proxy pattern)

Press **M** in the game to open the level menu. Choose with W/S or the arrow
keys and open a level with Enter (or press 1-9). Esc or M closes the menu.
Only level 1 is open at the start; finishing a level unlocks the next one.

The server builds the menu in `server/level/menu`:

| Role | Class | Job |
|---|---|---|
| Subject | `ILevelEntry` | One menu row: number, name, difficulty, `isUnlocked()`, `isLoaded()`, `getLevel()` |
| RealSubject | `RealLevelEntry` | Builds its `Level` through the Director right away, in the constructor. Has no locks |
| Proxy | `LevelEntryProxy` | Stands in for `RealLevelEntry` and adds the three features below |
| Client | `LevelMenu`, `LevelSequence`, `GameWorld` | Use only `ILevelEntry` |

What `LevelEntryProxy` adds:

- **Delayed creation (virtual proxy):** it creates the `RealLevelEntry` (and its
  `Level`) the first time the level is opened. Opening the menu builds nothing,
  and a level that is never played is never built. The name and difficulty come
  from the proxy itself, so it doesn't need to build the level to answer.
- **Security (protection proxy):** before handing out a level it checks
  `LevelProgress`. A locked level throws `LevelLockedException`, and the client
  shows the message. The server runs this check, so a modified client still
  can't skip levels.
- **Added functionality:** it caches the built level and keeps statistics
  (`getOpenCount()`, `getDeniedCount()`, `getBuildNanos()`). It also logs to the
  server console, for example `[LevelProxy] Level 1 (Cave) built on first use in 5.378 ms`.

Network messages: the server sends
`MENU:current|message|1,Cave,Easy,true,true;...` together with every `LEVEL:`
message, and the client sends `SELECT_LEVEL:n`.

### Swapping the implementation

`LevelMenu.create(Mode, descriptors)` is the only place that chooses the
implementation. `Mode.PROXY` puts a proxy in each menu row and `Mode.REAL` puts
a real entry there. Real entries build every level at start-up and leave every
level unlocked. To pick the mode, start the server with an argument:

```powershell
java -cp target\classes lt.escape.labyrinth.server.GameServer real
```

With no argument the server uses `PROXY`. With `real`, the Medium and Hard
builders open their log window as soon as the server starts. With the proxy,
that window opens only when one of those levels is played.

### Speed and memory

`ProxyBenchmark` compares the two implementations. It builds a menu with N
levels (default 2000) using the Easy builder, because the Medium and Hard
builders write to a Swing window that would distort the timings. Each scenario
runs 5 times and the median is reported:

```powershell
New-Item -ItemType Directory -Force target\proxy-bench | Out-Null
$sources = Get-ChildItem src\main\java -Recurse -Filter *.java
javac --release 21 -d target\proxy-bench $sources.FullName
java -Xms512m -Xmx512m -cp target\proxy-bench lt.escape.labyrinth.server.level.menu.ProxyBenchmark proxy
java -Xms512m -Xmx512m -cp target\proxy-bench lt.escape.labyrinth.server.level.menu.ProxyBenchmark real
```

Results from one run (2000 levels, JDK 25, Windows 11). Your numbers will differ:

| Scenario | Proxy: time | Proxy: heap | Real: time | Real: heap |
|---|---|---|---|---|
| Open menu (nothing played) | 0.43 ms | 102 KiB | 3.43 ms | 1934 KiB |
| Open menu + play 1 level | 0.49 ms | 103 KiB | 1.65 ms | 1962 KiB |
| Open menu + play all levels | 2.55 ms | 2027 KiB | 1.67 ms | 1962 KiB |
| Repeated `getLevel()` on a built level | 2.52 ns/call | – | 0.90 ns/call | – |

What the results show:

- **Common case: the menu is opened and one level is played.** The proxy uses
  about 19× less memory, and creating the menu is about 8× faster, because the
  levels aren't built.
- **Worst case for the proxy: every level is built.** The proxy ends up with a
  little more memory than the real entries (about 3% more, from the proxy object
  and its statistics) and a little more time.
- **Each call through the proxy** costs a lock check and a counter update. That
  adds about 1.6 ns per call, which is too small to notice when a level is
  opened once per menu selection.
- **About the numbers:** heap is measured with `Runtime` after `System.gc()`, so
  the values are approximate.

The proxy test can be run the same way as the other standalone tests:

```powershell
New-Item -ItemType Directory -Force target\proxy-tests | Out-Null
$sources = Get-ChildItem src\main\java -Recurse -Filter *.java
javac --release 21 -d target\proxy-tests $sources.FullName src\test\java\lt\escape\labyrinth\server\level\menu\LevelMenuProxyTest.java
if ($LASTEXITCODE -eq 0) { java -cp target\proxy-tests lt.escape.labyrinth.server.level.menu.LevelMenuProxyTest }
```


## In-game console

Press `` ` `` in a client window to open its console; `` ` `` or Esc closes it.
Commands act on that client's own player, e.g. `+right` / `-right`, `+jump`,
`right 40`, `wait 60`, `repeat 3 { +jump; wait 40 }`. Type `help` for the full list.

Every line runs on its own thread, so `wait` never freezes the game, and
`repeat 10 { +jump; wait 40 }` followed by `right 100` does both at once.
`cancel` stops everything still running.