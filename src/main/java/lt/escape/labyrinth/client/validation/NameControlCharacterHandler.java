package lt.escape.labyrinth.client.validation;

public final class NameControlCharacterHandler
        extends NameValidationHandler {

    @Override
    protected String check(String name) {
        if (name.codePoints().anyMatch(Character::isISOControl)) {
            return "The name cannot contain control characters.";
        }

        return null;
    }
}