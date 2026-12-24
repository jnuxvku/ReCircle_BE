package com.recircle.post;

import com.fasterxml.jackson.annotation.JsonValue;

/** posted -> reserved -> pickedUp -> recycled. Cancelling a reservation goes back to posted. */
public enum PostStatus {
    POSTED("posted"), RESERVED("reserved"), PICKED_UP("pickedUp"), RECYCLED("recycled");

    private final String json;

    PostStatus(String json) {
        this.json = json;
    }

    @JsonValue
    public String json() {
        return json;
    }
}
