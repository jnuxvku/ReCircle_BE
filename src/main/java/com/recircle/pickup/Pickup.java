package com.recircle.pickup;

import com.recircle.common.ApiException;
import com.recircle.post.Post;
import com.recircle.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/** One reservation of one post. Cancelled ones stay as history. */
@Entity
public class Pickup {
    @Id
    private String id;
    @ManyToOne(optional = false)
    private Post post;
    @ManyToOne(optional = false)
    private AppUser collector;
    private LocalDate pickupDate;
    private LocalTime pickupTime;
    @Column(length = 500)
    private String message;
    @Enumerated(EnumType.STRING)
    private PickupStatus status;

    // Set when the collector picks it up
    private Double kg;
    private boolean scaleUsed;
    @Enumerated(EnumType.STRING)
    private Sorted sorted;
    private Instant completedAt;
    private String thanks;

    // Set once at the drop-off and never recalculated
    private String dropoffId;
    private Double finalKg;
    private Double finalCo2;
    private Instant recycledAt;
    /** false when nothing was weighed and finalKg is the estimate. Null on rows from before this existed: those were weighed */
    private Boolean measured;

    protected Pickup() {}

    public Pickup(Post post, AppUser collector, LocalDate date, LocalTime time, String message) {
        this.id = UUID.randomUUID().toString();
        this.post = post;
        this.collector = collector;
        this.pickupDate = date;
        this.pickupTime = time;
        this.message = message;
        this.status = post.isSample() ? PickupStatus.CONFIRMED : PickupStatus.WAITING;
    }

    public void confirm() {
        requireStatus(PickupStatus.WAITING);
        status = PickupStatus.CONFIRMED;
    }

    public void reschedule(LocalDate date, LocalTime time) {
        requireOpen();
        pickupDate = date;
        pickupTime = time;
    }

    public void cancel() {
        requireOpen();
        status = PickupStatus.CANCELLED;
    }

    public void complete(double kg, boolean scaleUsed, Sorted sorted, Instant at) {
        requireStatus(PickupStatus.CONFIRMED);
        this.kg = kg;
        this.scaleUsed = scaleUsed;
        this.sorted = sorted;
        this.completedAt = at;
        status = PickupStatus.COMPLETED;
    }

    public void thank(String tag) {
        requireStatus(PickupStatus.COMPLETED);
        thanks = tag;
    }

    public void recycle(String dropoffId, double finalKg, double finalCo2, boolean measured, Instant at) {
        requireStatus(PickupStatus.COMPLETED);
        if (recycledAt != null) throw ApiException.conflict("ALREADY_DROPPED_OFF", "This pickup was already dropped off.");
        this.dropoffId = dropoffId;
        this.finalKg = finalKg;
        this.finalCo2 = finalCo2;
        this.measured = measured;
        this.recycledAt = at;
    }

    private void requireOpen() {
        if (status != PickupStatus.WAITING && status != PickupStatus.CONFIRMED) {
            throw ApiException.conflict("WRONG_STATUS", "This pickup is already " + status.json() + ".");
        }
    }

    private void requireStatus(PickupStatus needed) {
        if (status != needed) {
            throw ApiException.conflict("WRONG_STATUS", "This pickup is " + status.json() + ", not " + needed.json() + ".");
        }
    }

    public String getId() { return id; }
    public Post getPost() { return post; }
    public AppUser getCollector() { return collector; }
    public LocalDate getPickupDate() { return pickupDate; }
    public LocalTime getPickupTime() { return pickupTime; }
    public String getMessage() { return message; }
    public PickupStatus getStatus() { return status; }
    public Double getKg() { return kg; }
    public boolean isScaleUsed() { return scaleUsed; }
    public Sorted getSorted() { return sorted; }
    public Instant getCompletedAt() { return completedAt; }
    public String getThanks() { return thanks; }
    public Double getFinalKg() { return finalKg; }
    public Double getFinalCo2() { return finalCo2; }
    /** Whether the final weight came from a scale. Null before the drop-off */
    public Boolean getMeasured() { return recycledAt == null ? null : !Boolean.FALSE.equals(measured); }
    /** The best weight known so far */
    public double bestKg() { return finalKg != null ? finalKg : kg != null ? kg : post.getKg(); }
    public double bestCo2() { return finalCo2 != null ? finalCo2 : post.getMaterial().co2(bestKg()); }
    public Instant getRecycledAt() { return recycledAt; }
}
