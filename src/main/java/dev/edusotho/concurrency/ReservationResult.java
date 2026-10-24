package dev.edusotho.concurrency;

public final class ReservationResult {
    private final String requestId;
    private final int requestedQuantity;
    private final int remaining;
    private final boolean accepted;
    private final boolean replay;

    private ReservationResult(String requestId, int requestedQuantity, int remaining, boolean accepted, boolean replay) {
        this.requestId = requestId;
        this.requestedQuantity = requestedQuantity;
        this.remaining = remaining;
        this.accepted = accepted;
        this.replay = replay;
    }

    static ReservationResult accepted(String requestId, int quantity, int remaining) {
        return new ReservationResult(requestId, quantity, remaining, true, false);
    }

    static ReservationResult rejected(String requestId, int quantity, int remaining) {
        return new ReservationResult(requestId, quantity, remaining, false, false);
    }

    ReservationResult asReplay() {
        return new ReservationResult(requestId, requestedQuantity, remaining, accepted, true);
    }

    public String getRequestId() { return requestId; }
    public int getRequestedQuantity() { return requestedQuantity; }
    public int getRemaining() { return remaining; }
    public boolean isAccepted() { return accepted; }
    public boolean isReplay() { return replay; }
}
