package com.recircle.dropoff;

import com.recircle.user.AppUser;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.Instant;

@Entity
public class Dropoff {
    @Id
    private String id;
    @ManyToOne(optional = false)
    private AppUser collector;
    private double scaleKg;
    private Instant createdAt;

    protected Dropoff() {}

    public Dropoff(String id, AppUser collector, double scaleKg, Instant createdAt) {
        this.id = id;
        this.collector = collector;
        this.scaleKg = scaleKg;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
}
