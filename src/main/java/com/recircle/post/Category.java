package com.recircle.post;

import com.fasterxml.jackson.annotation.JsonValue;

public enum Category {
    RECYCLABLE, FOOD, OTHER, HAZARD;

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }
}
