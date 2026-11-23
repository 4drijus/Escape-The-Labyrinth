package lt.escape.labyrinth.client.console;

import java.util.List;

/** INTERPRETER: NonterminalExpression. "a; b; c" -- interprets its parts one after another. */
final class SequenceExpression implements Expression {

    private final List<Expression> parts;

    SequenceExpression(List<Expression> parts) {
        this.parts = List.copyOf(parts);
    }

    @Override
    public void interpret(ConsoleContext context) {
        for (Expression part : parts) {
            context.checkCancelled();
            part.interpret(context);
        }
    }
}
