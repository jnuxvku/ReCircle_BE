package com.recircle.classify;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.recircle.post.Category;
import com.recircle.post.Material;
import java.util.List;
import java.util.Map;

/**
 * What the app shows for a photo.
 * status "ok": cat, material, kg, qty, confidence, and itemKey (sample), names (by language) or item (free text).
 * status "unsure": confidence. status "rejected": reason (hazard | not-recyclable).
 * The built-in model also sends guesses with every status, most likely first, for the user to choose from.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Classification(
        String status, Category cat, Material material, Double kg, Integer qty, Integer confidence,
        String itemKey, String item, String reason, Map<String, String> names, List<Guess> guesses) {

    /** {@code kg} is what one of these typically weighs: a photo does not show weight. */
    public record Guess(Category cat, Material material, double kg, int confidence, Map<String, String> names) {}

    static Classification ok(Guess g, List<Guess> guesses) {
        return new Classification("ok", g.cat, g.material, g.kg, 1, g.confidence, null, g.names.get("en"), null, g.names, guesses);
    }

    static Classification unsure(int confidence, List<Guess> guesses) {
        return new Classification("unsure", null, null, null, null, confidence, null, null, null, null, guesses);
    }

    static Classification hazard(Guess g, List<Guess> guesses) {
        return new Classification("rejected", null, null, null, null, g.confidence, null, g.names.get("en"), "hazard", g.names, guesses);
    }

    static Classification sampleOk() {
        return new Classification("ok", Category.RECYCLABLE, Material.PET, 0.4, 12, 94, "result.item", null, null, null, null);
    }

    static Classification sampleUnsure() {
        return new Classification("unsure", null, null, null, null, 52, null, null, null, null, null);
    }

    static Classification sampleRejected() {
        return new Classification("rejected", null, null, null, null, 91, null, null, "hazard", null, null);
    }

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
