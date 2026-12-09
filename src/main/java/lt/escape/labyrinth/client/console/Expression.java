package lt.escape.labyrinth.client.console;

/**
 * INTERPRETER: AbstractExpression. One piece of a console command.
 * CommandParser turns a typed line into a tree of these, and interpreting
 * the root runs the whole line.
 */
public interface Expression {
    void interpret(ConsoleContext context);
}
