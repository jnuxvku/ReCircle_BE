package com.recircle.pickup;

import com.fasterxml.jackson.annotation.JsonValue;

/** The collector's answer to "Was it sorted correctly?" */
public enum Sorted {
    YES, PARTLY, NO;

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }
}
