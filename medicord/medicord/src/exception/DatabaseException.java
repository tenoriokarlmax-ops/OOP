package exception;

// PILLAR: Exception handling (RULE 5)
/** Wraps SQLException inside the database/ package so the UI never sees JDBC types. */
public class DatabaseException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
