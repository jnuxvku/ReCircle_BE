package com.recircle.classify;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.recircle.post.Category;
import com.recircle.post.Material;

/**
 * What the AI server returns and the app shows.
 * status "ok": cat, material, kg, qty, confidence, and itemKey (sample) or item (free text).
 * status "unsure": confidence. status "rejected": reason (hazard | not-recyclable).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Classification(
        String status, Category cat, Material material, Double kg, Integer qty,
        Integer confidence, String itemKey, String item, String reason) {

    boolean isValid() {
        if (status == null) return false;
        return switch (status) {
            case "ok" -> cat != null && material != null && kg != null && kg > 0 && confidence != null;
            case "unsure" -> confidence != null;
            case "rejected" -> reason != null;
            default -> false;
        };
    }
}
