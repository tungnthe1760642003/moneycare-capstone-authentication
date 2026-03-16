package core.common.identity.authentication.model;

/**
 * Enum representing OTP delivery channels
 *
 * @author Duc
 */
public enum OtpChannel {
    EMAIL("EMAIL"),
    SMS("SMS");

    private final String value;

    OtpChannel(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static OtpChannel fromValue(String value) {
        for (OtpChannel channel : OtpChannel.values()) {
            if (channel.value.equalsIgnoreCase(value)) {
                return channel;
            }
        }
        throw new IllegalArgumentException("Unknown OTP channel: " + value);
    }

    @Override
    public String toString() {
        return value;
    }
}