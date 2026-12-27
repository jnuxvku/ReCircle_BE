package com.recircle.post;

import com.fasterxml.jackson.annotation.JsonValue;
import com.recircle.common.Numbers;

/**
 * CO2e factors: kg avoided per kg recycled (food: composted) instead of landfilled. Same as FACTOR in the frontend.
 * EPA WARM v16, December 2023, net emissions in MTCO2E per short ton: (landfilling - recycling) / 0.907185.
 * PET 0.02 + 1.04 (exhibit 5-3), corrugated containers 0.18 + 3.14 and mixed paper 0.07 + 3.55 (3-7),
 * aluminium cans 0.02 + 9.13 (2-7), food waste 0.50 + 0.15 (organics 1-10). US averages.
 * OTHER mixes glass, metal, plastics and more, so nothing is claimed for it.
 */
public enum Material {
    PET(1.17), CARDBOARD(3.66), PAPER(3.99), ALU(10.09), FOOD(0.72), OTHER(0);

    private final double factor;

    Material(double factor) {
        this.factor = factor;
    }

    public double co2(double kg) {
        return Numbers.round3(factor * kg);
    }

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }
}
