package com.recircle.post;

import com.recircle.common.ApiException;
import com.recircle.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.Instant;

@Entity
public class Post {
    @Id
    private String id;
    @ManyToOne(optional = false)
    private AppUser giver;
    /** Set on sample posts only: the frontend's translation keys. */
    private String titleKey;
    private String descKey;
    @Column(length = 120)
    private String title;
    @Column(length = 1000)
    private String description;
    private String area;
    /** Exact pickup spot. Never leaves the server except to the giver and a confirmed collector. */
    private String address;
    private double lat;
    private double lng;
    @Enumerated(EnumType.STRING)
    private Category category;
    @Enumerated(EnumType.STRING)
    private Material material;
    private double kg;
    private int qty;
    private int windowIdx;
    private boolean door;
    /** Saves that sample posts start with. */
    private int baseSaves;
    @Enumerated(EnumType.STRING)
    private PostStatus status = PostStatus.POSTED;
    private Instant createdAt;

    protected Post() {}

    public Post(String id, AppUser giver, String title, String description, Category category, Material material,
            double kg, int qty, int windowIdx, boolean door, Place place, Instant createdAt) {
        this.id = id;
        this.giver = giver;
        this.title = title;
        this.description = description;
        this.category = category;
        this.material = material;
        this.kg = kg;
        this.qty = qty;
        this.windowIdx = windowIdx;
        this.door = door;
        this.area = place.area();
        this.address = place.address();
        this.lat = place.lat();
        this.lng = place.lng();
        this.createdAt = createdAt;
    }

    public record Place(String area, String address, double lat, double lng) {}

    public Post asSample(String key, int saves) {
        this.titleKey = "post." + key + ".title";
        this.descKey = "post." + key + ".desc";
        this.baseSaves = saves;
        return this;
    }

    /** The only way to change the status, so an illegal step always fails. */
    public void move(PostStatus from, PostStatus to) {
        if (status != from) {
            throw ApiException.conflict("WRONG_STATUS",
                    "This post is " + status.json() + ", but it must be " + from.json() + " for this step.");
        }
        status = to;
    }

    public String getId() { return id; }
    public AppUser getGiver() { return giver; }
    public String getTitleKey() { return titleKey; }
    public String getDescKey() { return descKey; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getArea() { return area; }
    public String getAddress() { return address; }
    public double getLat() { return lat; }
    public double getLng() { return lng; }
    public Category getCategory() { return category; }
    public Material getMaterial() { return material; }
    public double getKg() { return kg; }
    public int getQty() { return qty; }
    public int getWindowIdx() { return windowIdx; }
    public boolean isDoor() { return door; }
    public int getBaseSaves() { return baseSaves; }
    public PostStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
