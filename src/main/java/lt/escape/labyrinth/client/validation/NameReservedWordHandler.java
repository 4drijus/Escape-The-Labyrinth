package lt.escape.labyrinth.client.validation;

import java.util.Locale;
import java.util.Set;

public final class NameReservedWordHandler
        extends NameValidationHandler {

    private static final Set<String> RESERVED_NAMES =
            Set.of("SERVER", "SYSTEM");

    @Override
    protected String check(String name) {
        if (RESERVED_NAMES.contains(name.toUpperCase(Locale.ROOT))) {
            return "This name is reserved. Please choose another one.";
        }

        return null;
    }
}