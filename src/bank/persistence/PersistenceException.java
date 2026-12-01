package bank.persistence;

/** Unchecked wrapper for database errors, so controllers don't have to handle SQLException. */
public class PersistenceException extends RuntimeException {
    public PersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
