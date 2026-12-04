package exception;

// PILLAR: Exception handling (RULE 5)
/** Thrown by model setters when input is invalid. Message is safe to show in the UI. */
public class ValidationException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
