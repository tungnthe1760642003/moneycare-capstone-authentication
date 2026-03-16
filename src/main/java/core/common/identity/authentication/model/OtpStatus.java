package core.common.identity.authentication.model;

/**
 * Enum representing OTP request status
 *
 * @author Duc
 */
public enum OtpStatus {
    PENDING("pending"),
    VERIFIED("verified"),
    EXPIRED("expired"),
    REVOKED("revoked");

    private final String value;

    OtpStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static OtpStatus fromValue(String value) {
        for (OtpStatus status : OtpStatus.values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown OTP status: " + value);
    }

    @Override
    public String toString() {
        return value;
    }
}