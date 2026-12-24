package com.recircle.pickup;

import com.fasterxml.jackson.annotation.JsonValue;

/** WAITING is for hand-over posts: the giver has to be home, so they confirm the time first. */
public enum PickupStatus {
    WAITING, CONFIRMED, COMPLETED, CANCELLED;

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }
}
