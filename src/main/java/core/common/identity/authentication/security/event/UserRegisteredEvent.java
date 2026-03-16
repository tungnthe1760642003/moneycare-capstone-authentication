package core.common.identity.authentication.security.event;

public record UserRegisteredEvent(String userId, String locale, Integer version) {}
