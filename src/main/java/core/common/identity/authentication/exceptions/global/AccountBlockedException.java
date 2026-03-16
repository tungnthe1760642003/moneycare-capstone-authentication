package core.common.identity.authentication.exceptions.global;

/**
 * Exception thrown when user account is blocked
 */
public class AccountBlockedException extends RuntimeException {
    public AccountBlockedException(String message) {
        super(message);
    }

    public AccountBlockedException(String message, Throwable cause) {
        super(message, cause);
    }
}
