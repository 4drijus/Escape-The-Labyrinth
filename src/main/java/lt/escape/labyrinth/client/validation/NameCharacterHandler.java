package lt.escape.labyrinth.client.validation;

public final class NameCharacterHandler extends NameValidationHandler {

    @Override
    protected String check(String name) {
        boolean allowed = name.codePoints().allMatch(
                character -> Character.isLetterOrDigit(character)
                        || character == ' '
                        || character == '_'
                        || character == '-'
        );

        if (!allowed) {
            return "Use only letters, digits, spaces, _ and -.";
        }

        return null;
    }
}