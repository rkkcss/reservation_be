package hu.daniinc.reservation.domain.enumeration;

public enum SubscriptionStatus {
    TRIALING,
    ACTIVE,
    PAST_DUE,
    CANCELED,
    UNPAID,
    INCOMPLETE;

    public static SubscriptionStatus fromStripe(String s) {
        return switch (s) {
            case "active" -> ACTIVE;
            case "trialing" -> TRIALING;
            case "past_due" -> PAST_DUE;
            case "canceled" -> CANCELED;
            case "unpaid" -> UNPAID;
            default -> INCOMPLETE; // incomplete, incomplete_expired, paused
        };
    }
}
