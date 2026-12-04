package exception;

// PILLAR: Exception handling (RULE 5)
/** Thrown by AuthService on invalid credentials or a database failure during login. */
public class AuthException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public AuthException(String message) {
        super(message);
    }

    public AuthException(String message, Throwable cause) {
        super(message, cause);
    }
}
