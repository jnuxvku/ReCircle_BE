package com.recircle.post;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Favorite {
    /** "postId:userId", so saving twice is the same row. */
    @Id
    private String id;
    private String postId;
    private String userId;

    protected Favorite() {}

    public Favorite(String postId, String userId) {
        this.id = key(postId, userId);
        this.postId = postId;
        this.userId = userId;
    }

    public static String key(String postId, String userId) {
        return postId + ":" + userId;
    }

    public String getPostId() { return postId; }
    public String getUserId() { return userId; }
}
