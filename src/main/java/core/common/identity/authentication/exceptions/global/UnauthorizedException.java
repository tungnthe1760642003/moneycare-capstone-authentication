package core.common.identity.authentication.exceptions.global;

public class UnauthorizedException extends RuntimeException {
    private final String requiredRole;
    private final String attemptedAction;

    public UnauthorizedException(String requiredRole, String attemptedAction) {
        super("Requires role '" + requiredRole + "' to perform '" + attemptedAction + "'");
        this.requiredRole = requiredRole;
        this.attemptedAction = attemptedAction;
    }

    public UnauthorizedException(String message) {
        super(message);
        this.requiredRole = null;
        this.attemptedAction = null;
    }

    // Getter methods
    public String getRequiredRole() {
        return requiredRole;
    }

    public String getAttemptedAction() {
        return attemptedAction;
    }
}