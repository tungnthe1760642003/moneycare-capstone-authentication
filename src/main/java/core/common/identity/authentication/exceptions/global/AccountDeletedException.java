package core.common.identity.authentication.exceptions.global;

/**
 * Exception thrown when user account has been deleted
 */
public class AccountDeletedException extends RuntimeException {
    public AccountDeletedException(String message) {
        super(message);
    }

    public AccountDeletedException(String message, Throwable cause) {
        super(message, cause);
    }
}
