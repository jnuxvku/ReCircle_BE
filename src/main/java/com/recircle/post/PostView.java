package com.recircle.post;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.recircle.pickup.PickupView;
import java.time.Instant;
import java.util.List;

/** A post as one caller may see it. {@code address} and {@code pickup} are left out when they are not theirs to see. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PostView(
        String id, String titleKey, String title, String descKey, String desc,
        String area, String address, double lat, double lng, int distM,
        Instant createdAt, Category cat, Material material, double kg, int qty, int windowIdx, boolean door,
        long saves, boolean saved, String giver, int giverShares, String owner, PostStatus status,
        List<String> photos, PickupView pickup) {}
