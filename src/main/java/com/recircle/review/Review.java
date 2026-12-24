package com.recircle.review;

import com.recircle.common.ApiException;
import com.recircle.post.Category;
import com.recircle.post.Material;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.time.Instant;

/** An AI result that a person should check. Decisions become training data. */
@Entity
public class Review {
    @Id
    private String id;
    /** Translation key of a sample item; null for photos sent from the app. */
    private String titleKey;
    private int confidence;
    @Enumerated(EnumType.STRING)
    private Category cat;
    @Enumerated(EnumType.STRING)
    private Material material;
    /** True when the resident answered the follow-up question. */
    private boolean answered;
    /** Null while pending. */
    private Boolean aiCorrect;
    @Enumerated(EnumType.STRING)
    private Category finalLabel;
    private Instant createdAt;

    protected Review() {}

    public Review(String id, String titleKey, int confidence, Category cat, Material material, boolean answered, Instant createdAt) {
        this.id = id;
        this.titleKey = titleKey;
        this.confidence = confidence;
        this.cat = cat;
        this.material = material;
        this.answered = answered;
        this.createdAt = createdAt;
    }

    public void decide(boolean correct, Category label) {
        if (aiCorrect != null) throw ApiException.conflict("ALREADY_REVIEWED", "This item was already reviewed.");
        aiCorrect = correct;
        finalLabel = correct ? cat : label;
    }

    public String getId() { return id; }
    public String getTitleKey() { return titleKey; }
    public int getConfidence() { return confidence; }
    public Category getCat() { return cat; }
    public Material getMaterial() { return material; }
    public boolean isAnswered() { return answered; }
    public Boolean getAiCorrect() { return aiCorrect; }
    public Category getFinalLabel() { return finalLabel; }
}
