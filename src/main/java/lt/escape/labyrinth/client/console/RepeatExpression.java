package lt.escape.labyrinth.client.console;

/** INTERPRETER: NonterminalExpression. "repeat 3 { ... }" -- interprets its body several times. */
final class RepeatExpression implements Expression {

    private final int times;
    private final Expression body;

    RepeatExpression(int times, Expression body) {
        this.times = times;
        this.body = body;
    }

    @Override
    public void interpret(ConsoleContext context) {
        for (int i = 0; i < times; i++) {
            context.checkCancelled();
            body.interpret(context);
        }
    }
}
