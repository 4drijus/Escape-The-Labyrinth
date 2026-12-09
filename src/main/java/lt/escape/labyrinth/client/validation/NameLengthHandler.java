package lt.escape.labyrinth.client.validation;

public final class NameLengthHandler extends NameValidationHandler {

    @Override
    protected String check(String name) {
        int length = name.codePointCount(0, name.length());

        if (length > 20) {
            return "The name must contain no more than 20 characters.";
        }

        return null;
    }
}