package com.recircle.pickup;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.recircle.post.PostView;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/** {@code collectorPickups} counts the collector's completed pickups. {@code kg} is the collector's weight; {@code finalKg} and {@code finalCo2} appear after the drop-off, with {@code measured} false when nobody weighed the load. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PickupView(
        String postId, LocalDate date, @JsonFormat(pattern = "HH:mm") LocalTime time, PickupStatus status, String message,
        String collector, int collectorPickups,
        Double kg, Boolean scaleUsed, Sorted sorted, Instant completedAt, String thanks,
        Double finalKg, Double finalCo2, Boolean measured, PostView post) {

    public static PickupView of(Pickup p, PostView post, int collectorPickups) {
        if (p == null) return null;
        return new PickupView(
                p.getPost().getId(), p.getPickupDate(), p.getPickupTime(), p.getStatus(), p.getMessage(),
                p.getCollector().getName(), collectorPickups,
                p.getKg(), p.getKg() == null ? null : p.isScaleUsed(), p.getSorted(), p.getCompletedAt(), p.getThanks(),
                p.getFinalKg(), p.getFinalCo2(), p.getMeasured(), post);
    }
}
