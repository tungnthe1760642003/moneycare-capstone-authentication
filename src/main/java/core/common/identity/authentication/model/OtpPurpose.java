package core.common.identity.authentication.model;

/**
 * Enum for OTP purposes
 * 
 * @author Duc
 */
public enum OtpPurpose {
    SIGNUP("SIGNUP"),
    PASSWORD_RESET("PASSWORD_RESET"),
    EMAIL_VERIFICATION("EMAIL_VERIFICATION");

    private final String value;

    OtpPurpose(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static OtpPurpose fromValue(String value) {
        for (OtpPurpose purpose : values()) {
            if (purpose.value.equalsIgnoreCase(value) || purpose.name().equalsIgnoreCase(value)) {
                return purpose;
            }
        }
        throw new IllegalArgumentException("Unknown OTP purpose: " + value);
    }
}