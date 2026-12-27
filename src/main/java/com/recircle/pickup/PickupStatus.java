package com.recircle.pickup;

import com.fasterxml.jackson.annotation.JsonValue;

/** Every pickup starts WAITING: the giver accepts the collector first, and only then is the address shown.
 * Sample posts have nobody behind them to accept, so those start CONFIRMED. */
public enum PickupStatus {
    WAITING, CONFIRMED, COMPLETED, CANCELLED;

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }
}
