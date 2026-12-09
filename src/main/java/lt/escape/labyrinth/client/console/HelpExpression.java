package lt.escape.labyrinth.client.console;

/** INTERPRETER: TerminalExpression. "help" -- the command list. */
final class HelpExpression implements Expression {

    private static final String[] LINES = {
            "+left / -left                  hold left / let go (+right / -right the same)",
            "+jump                          jump (-jump does nothing, like a released key)",
            "right 40                       hold right for 40 ticks, then let go",
            "wait 60                        let the game run 60 ticks (about a second); wait = 1 tick",
            "repeat 3 { +jump; wait 40 }    run the block 3 times",
            "a; b; c                        several commands on one line",
            "status                         where you, the other player and the door are",
            "save / load                    checkpoint, same as F5 / F9",
            "snapshot start / restore start save the whole game under a name / go back to it",
            "expect x > 150                 check x, y, health or level (< > <= >= == !=)",
            "expect door open               check the door (open / closed)",
            "clear                          clear the console",
            "cancel                         stop everything still running",
            "up / down arrow                earlier commands",
            "` or Esc                       close the console (` in the game opens it)",
    };

    @Override
    public void interpret(ConsoleContext context) {
        for (String line : LINES) {
            context.print(line);
        }
    }
}
