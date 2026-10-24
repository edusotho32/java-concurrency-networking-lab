package dev.edusotho.concurrency;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * A small transactional boundary for a scarce resource.
 *
 * The monitor protects both the remaining capacity and the idempotency ledger,
 * so a retry can never decrement capacity twice.
 */
public final class SeatInventory {
    private int available;
    private final Map<String, ReservationResult> ledger = new HashMap<String, ReservationResult>();

    public SeatInventory(int initialCapacity) {
        if (initialCapacity < 0) {
            throw new IllegalArgumentException("initialCapacity must be non-negative");
        }
        this.available = initialCapacity;
    }

    public synchronized ReservationResult reserve(String requestId, int quantity) {
        Objects.requireNonNull(requestId, "requestId");
        if (requestId.trim().isEmpty()) {
            throw new IllegalArgumentException("requestId must not be blank");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }

        ReservationResult previous = ledger.get(requestId);
        if (previous != null) {
            if (previous.getRequestedQuantity() != quantity) {
                throw new IllegalArgumentException("requestId was already used with another quantity");
            }
            return previous.asReplay();
        }

        final ReservationResult result;
        if (available >= quantity) {
            available -= quantity;
            result = ReservationResult.accepted(requestId, quantity, available);
        } else {
            result = ReservationResult.rejected(requestId, quantity, available);
        }
        ledger.put(requestId, result);
        return result;
    }

    public synchronized int available() {
        return available;
    }

    public synchronized int processedRequestCount() {
        return ledger.size();
    }
}
