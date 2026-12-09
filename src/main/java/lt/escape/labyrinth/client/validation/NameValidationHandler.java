package lt.escape.labyrinth.client.validation;

import java.util.Objects;

public abstract class NameValidationHandler {

    private NameValidationHandler next;

    public NameValidationHandler setNext(NameValidationHandler next) {
        this.next = Objects.requireNonNull(next);
        return next;
    }

    // Returns an error message, or null when validation succeeds.
    public final String validate(String name) {
        Objects.requireNonNull(name);

        // atkomentuoti, kad matytusi tikrinimo kelias
        //System.out.println(getClass().getSimpleName());

        String error = check(name);

        if (error != null) {
            return error;
        }

        if (next != null) {
            return next.validate(name);
        }

        return null;
    }

    protected abstract String check(String name);
}