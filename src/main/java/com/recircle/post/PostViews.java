package com.recircle.post;

import com.recircle.common.Numbers;
import com.recircle.pickup.Pickup;
import com.recircle.pickup.PickupRepository;
import com.recircle.pickup.PickupStatus;
import com.recircle.pickup.PickupView;
import com.recircle.user.AppUser;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Builds {@link PostView}s, and decides here, in one place, who sees the exact address. */
@Component
public class PostViews {
    /** Where the app's "you are here" dot is, used when the client sends no position. */
    public static final double DEFAULT_LAT = 16.0640;
    public static final double DEFAULT_LNG = 108.2085;

    private final FavoriteRepository favorites;
    private final PhotoRepository photos;
    private final PickupRepository pickups;

    PostViews(FavoriteRepository favorites, PhotoRepository photos, PickupRepository pickups) {
        this.favorites = favorites;
        this.photos = photos;
        this.pickups = pickups;
    }

    public PostView one(Post post, AppUser caller) {
        return all(List.of(post), caller, DEFAULT_LAT, DEFAULT_LNG).getFirst();
    }

    public List<PostView> all(List<Post> posts, AppUser caller, double lat, double lng) {
        if (posts.isEmpty()) return List.of();
        List<String> ids = posts.stream().map(Post::getId).toList();
        Map<String, List<Favorite>> favs = favorites.findByPostIdIn(ids).stream().collect(Collectors.groupingBy(Favorite::getPostId));
        Map<String, List<String>> photoUrls = photos.findRefs(Photo.Kind.SHARE, ids).stream().collect(Collectors.groupingBy(
                PhotoRepository.Ref::refId, Collectors.mapping(r -> "/photos/" + r.id(), Collectors.toList())));
        Map<String, Pickup> active = pickups.findByPostIdInAndStatusNot(ids, PickupStatus.CANCELLED).stream()
                .collect(Collectors.toMap(p -> p.getPost().getId(), Function.identity()));
        return posts.stream()
                .map(p -> view(p, caller, lat, lng, favs.getOrDefault(p.getId(), List.of()),
                        photoUrls.getOrDefault(p.getId(), List.of()), active.get(p.getId())))
                .toList();
    }

    private PostView view(Post p, AppUser caller, double lat, double lng, List<Favorite> favs, List<String> photoUrls, Pickup pickup) {
        boolean mine = p.getGiver().is(caller);
        boolean collecting = pickup != null && pickup.getCollector().is(caller);
        boolean exact = mine || (collecting && pickup.getStatus() != PickupStatus.WAITING);
        return new PostView(
                p.getId(), p.getTitleKey(), p.getTitle(), p.getDescKey(), p.getDescription(),
                p.getArea(), exact ? p.getAddress() : null,
                exact ? p.getLat() : approximate(p.getLat()), exact ? p.getLng() : approximate(p.getLng()),
                Numbers.distanceM(lat, lng, approximate(p.getLat()), approximate(p.getLng())),
                p.getCreatedAt(), p.getCategory(), p.getMaterial(), p.getKg(), p.getQty(), p.getWindowIdx(), p.isDoor(),
                p.getBaseSaves() + favs.size(), favs.stream().anyMatch(f -> f.getUserId().equals(caller.getId())),
                p.getGiver().getName(), p.getGiver().getHistory(), mine ? "me" : "other", p.getStatus(), photoUrls,
                mine || collecting ? PickupView.of(pickup, null) : null);
    }

    /** 3 decimals is a grid of about 110 m. */
    private static double approximate(double degrees) {
        return Math.round(degrees * 1000) / 1000.0;
    }
}
