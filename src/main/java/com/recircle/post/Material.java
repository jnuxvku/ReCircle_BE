package com.recircle.post;

import com.fasterxml.jackson.annotation.JsonValue;
import com.recircle.common.Numbers;

/**
 * CO2e factors are kg avoided per kg. PLACEHOLDERS, same as FACTOR in the frontend, until the
 * Data team's EPA WARM v16 table is ready.
 */
public enum Material {
    PET(1.5), CARDBOARD(1.3), PAPER(1.28), ALU(9), FOOD(0.2), OTHER(0);

    private final double factor;

    Material(double factor) {
        this.factor = factor;
    }

    public double co2(double kg) {
        return Numbers.round2(factor * kg);
    }

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }
}
