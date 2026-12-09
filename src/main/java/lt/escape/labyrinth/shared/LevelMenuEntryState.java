package lt.escape.labyrinth.shared;

/**
 * Render-only snapshot of one level-menu row, as sent to the clients.
 * The server decides "unlocked"; the client only displays it.
 */
public record LevelMenuEntryState(
        int number,
        String name,
        String difficulty,
        boolean unlocked,
        boolean loaded
) {

}
