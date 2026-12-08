package lt.escape.labyrinth.client.console;

import lt.escape.labyrinth.shared.PlayerCommand;

import java.util.ArrayList;
import java.util.List;

/**
 * INTERPRETER: builds the expression tree (the abstract syntax tree) for
 * one console line. CS:GO-style grammar:
 *
 *   script    := statement (';' statement)*
 *   statement := '+' button | '-' button | walk | 'wait' [N]
 *              | 'repeat' N '{' script '}'
 *              | 'snapshot' NAME | 'restore' NAME | 'expect' check
 *              | 'status' | 'save' | 'load' | 'help' | 'clear'
 *   button    := 'left' | 'right' | 'jump'   ('moveleft' / 'moveright' work too, as in CS:GO)
 *   walk      := ('left' | 'right') N
 *   check     := ('x' | 'y' | 'health' | 'level') [op] N  |  'door' ('open' | 'closed')
 *   op        := '<' | '>' | '<=' | '>=' | '==' | '=' | '!='     (none means ==)
 *
 * "+right" holds right until "-right". "right 40" is shorthand for
 * "+right; wait 40; -right" and is built from exactly those three
 * expressions. "wait" alone waits one tick, like in CS:GO.
 */
public final class CommandParser {

    private static final int MAX_TICKS = 6000;  // about 100 seconds
    private static final int MAX_REPEAT = 1000;

    /** A line that doesn't follow the grammar; the message says what's wrong. */
    public static final class SyntaxError extends RuntimeException {
        SyntaxError(String message) {
            super(message);
        }
    }

    public Expression parse(String line) {
        Tokens tokens = new Tokens(tokenize(line));
        Expression script = script(tokens);
        if (tokens.hasNext()) {
            throw new SyntaxError("unexpected '" + tokens.peek() + "'");
        }
        return script;
    }

    private Expression script(Tokens tokens) {
        List<Expression> statements = new ArrayList<>();
        while (tokens.hasNext() && !tokens.peek().equals("}")) {
            if (tokens.peek().equals(";")) {
                tokens.next();
                continue;
            }
            statements.add(statement(tokens));
            if (tokens.hasNext() && !tokens.peek().equals(";") && !tokens.peek().equals("}")) {
                throw new SyntaxError("expected ';' before '" + tokens.peek() + "'");
            }
        }
        return statements.size() == 1 ? statements.get(0) : new SequenceExpression(statements);
    }

    private Expression statement(Tokens tokens) {
        String word = tokens.next();
        return switch (word) {
            case "+left", "+moveleft" -> new PressExpression(PlayerCommand.LEFT);
            case "-left", "-moveleft" -> new ReleaseExpression(PlayerCommand.LEFT);
            case "+right", "+moveright" -> new PressExpression(PlayerCommand.RIGHT);
            case "-right", "-moveright" -> new ReleaseExpression(PlayerCommand.RIGHT);
            case "+jump" -> new PressExpression(PlayerCommand.JUMP);
            case "-jump" -> new ReleaseExpression(PlayerCommand.JUMP);
            case "left" -> walk(PlayerCommand.LEFT, word, tokens);
            case "right" -> walk(PlayerCommand.RIGHT, word, tokens);
            case "jump" -> throw new SyntaxError("unknown command 'jump' -- did you mean +jump?");
            case "stop" -> throw new SyntaxError("unknown command 'stop' -- use -left / -right");
            case "wait" -> new WaitExpression(
                    tokens.hasNext() && isNumber(tokens.peek()) ? number(tokens, "wait", MAX_TICKS, "wait 60") : 1);
            case "repeat" -> {
                int times = number(tokens, "repeat", MAX_REPEAT, "repeat 3 { +jump; wait 40 }");
                tokens.expect("{", "repeat needs a { ... } block, e.g. repeat 3 { +jump; wait 40 }");
                Expression body = script(tokens);
                tokens.expect("}", "missing '}'");
                yield new RepeatExpression(times, body);
            }
            case "snapshot" -> new SnapshotExpression(name(tokens, "snapshot"));
            case "restore" -> new RestoreExpression(name(tokens, "restore"));
            case "expect" -> expect(tokens);
            case "status" -> new StatusExpression();
            case "save" -> new CheckpointExpression(PlayerCommand.SAVE);
            case "load" -> new CheckpointExpression(PlayerCommand.LOAD);
            case "help" -> new HelpExpression();
            case "clear" -> new ClearExpression();
            default -> throw new SyntaxError("unknown command '" + word + "' -- type help");
        };
    }

    /** "right 40": hold the direction for that many ticks, then let go. */
    private Expression walk(PlayerCommand direction, String word, Tokens tokens) {
        if (!tokens.hasNext() || !isNumber(tokens.peek())) {
            throw new SyntaxError("'" + word + "' needs a number of ticks, e.g. " + word
                    + " 40 -- or hold it with +" + word + " / -" + word);
        }
        int ticks = number(tokens, word, MAX_TICKS, word + " 40");
        return new SequenceExpression(List.of(
                new PressExpression(direction), new WaitExpression(ticks), new ReleaseExpression(direction)));
    }

    private String name(Tokens tokens, String command) {
        if (!tokens.hasNext() || !isWord(tokens.peek())) {
            throw new SyntaxError("'" + command + "' needs a name, e.g. " + command + " start");
        }
        return tokens.next();
    }

    private Expression expect(Tokens tokens) {
        String example = "expect x > 150, expect health 3, expect level 2, expect door open";
        if (!tokens.hasNext() || !isWord(tokens.peek())) {
            throw new SyntaxError("expect what? e.g. " + example);
        }
        String what = tokens.next();
        if (what.equals("door")) {
            String door = tokens.hasNext() ? tokens.next() : "";
            return switch (door) {
                case "open" -> new ExpectExpression(ExpectExpression.Subject.DOOR, "==", 0);
                case "closed" -> new ExpectExpression(ExpectExpression.Subject.DOOR, "!=", 0);
                default -> throw new SyntaxError("expect door open, or expect door closed");
            };
        }
        ExpectExpression.Subject subject = switch (what) {
            case "x" -> ExpectExpression.Subject.X;
            case "y" -> ExpectExpression.Subject.Y;
            case "health" -> ExpectExpression.Subject.HEALTH;
            case "level" -> ExpectExpression.Subject.LEVEL;
            default -> throw new SyntaxError("can't expect '" + what + "' -- use x, y, health, level or door"
                    + (what.matches("[xy].*[<>=!].*") ? " (put spaces around the comparison: expect x > 150)" : ""));
        };
        String operator = "==";
        if (tokens.hasNext() && List.of("<", ">", "<=", ">=", "==", "=", "!=").contains(tokens.peek())) {
            operator = tokens.next();
            if (operator.equals("=")) {
                operator = "==";
            }
        }
        if (!tokens.hasNext() || !isNumber(tokens.peek()) || tokens.peek().length() > 9) {
            throw new SyntaxError("'expect " + what + "' needs a number, e.g. " + example);
        }
        return new ExpectExpression(subject, operator, Integer.parseInt(tokens.next()));
    }

    private int number(Tokens tokens, String what, int max, String example) {
        if (!tokens.hasNext() || !isNumber(tokens.peek())) {
            throw new SyntaxError("'" + what + "' needs a number, e.g. " + example);
        }
        String digits = tokens.next();
        int value = digits.length() > 9 ? Integer.MAX_VALUE : Integer.parseInt(digits);
        if (value < 1 || value > max) {
            throw new SyntaxError("'" + what + "' takes a number from 1 to " + max);
        }
        return value;
    }

    private static boolean isNumber(String token) {
        return token.chars().allMatch(Character::isDigit);
    }

    private static boolean isWord(String token) {
        return !isNumber(token) && !token.equals(";") && !token.equals("{") && !token.equals("}");
    }

    /** Words and numbers, plus ; { } as separate tokens. Lower case, so commands aren't case sensitive. */
    private static List<String> tokenize(String line) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (char c : line.toLowerCase().toCharArray()) {
            boolean symbol = c == ';' || c == '{' || c == '}';
            if (Character.isWhitespace(c) || symbol) {
                if (!current.isEmpty()) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
                if (symbol) {
                    tokens.add(String.valueOf(c));
                }
            } else {
                current.append(c);
            }
        }
        if (!current.isEmpty()) {
            tokens.add(current.toString());
        }
        return tokens;
    }

    private static final class Tokens {
        private final List<String> list;
        private int position = 0;

        Tokens(List<String> list) {
            this.list = list;
        }

        boolean hasNext() {
            return position < list.size();
        }

        String peek() {
            return list.get(position);
        }

        String next() {
            return list.get(position++);
        }

        void expect(String token, String message) {
            if (!hasNext() || !peek().equals(token)) {
                throw new SyntaxError(message);
            }
            next();
        }
    }
}
