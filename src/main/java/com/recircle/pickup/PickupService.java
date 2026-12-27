package com.recircle.pickup;

import com.recircle.common.ApiException;
import com.recircle.post.Photo;
import com.recircle.post.PhotoRepository;
import com.recircle.post.Post;
import com.recircle.post.PostRepository;
import com.recircle.post.PostStatus;
import com.recircle.post.PostView;
import com.recircle.post.PostViews;
import com.recircle.user.AppUser;
import com.recircle.user.Role;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Every change locks the post row first, so steps on one post happen one at a time. */
@Service
@Transactional
public class PickupService {
    private static final int MAX_DAYS_AHEAD = 30;

    private final PostRepository posts;
    private final PickupRepository pickups;
    private final PhotoRepository photos;
    private final PostViews views;
    private final Clock clock;

    PickupService(PostRepository posts, PickupRepository pickups, PhotoRepository photos, PostViews views, Clock clock) {
        this.posts = posts;
        this.pickups = pickups;
        this.photos = photos;
        this.views = views;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<PickupView> list(AppUser caller) {
        caller.requireRole(Role.COLLECTOR);
        List<Pickup> mine = pickups.findByCollectorIdAndStatusNotOrderByPickupDateAscPickupTimeAsc(caller.getId(), PickupStatus.CANCELLED);
        Map<String, PostView> byId = views.all(mine.stream().map(Pickup::getPost).toList(), caller, PostViews.DEFAULT_LAT, PostViews.DEFAULT_LNG)
                .stream().collect(Collectors.toMap(PostView::id, Function.identity()));
        int completed = completedBy(caller);
        return mine.stream().map(p -> PickupView.of(p, byId.get(p.getPost().getId()), completed)).toList();
    }

    public PickupView reserve(String postId, LocalDate date, LocalTime time, String message, AppUser caller) {
        caller.requireRole(Role.COLLECTOR);
        Post post = lock(postId);
        if (post.getStatus() != PostStatus.POSTED) {
            throw ApiException.conflict("ALREADY_RESERVED", "Someone already reserved this post.");
        }
        LocalDate day = date == null ? LocalDate.now(clock) : date;
        requireBookable(day);
        post.move(PostStatus.POSTED, PostStatus.RESERVED);
        Pickup pickup = pickups.saveAndFlush(new Pickup(post, caller, day, time, message));
        return view(pickup, caller);
    }

    public PickupView confirm(String postId, AppUser caller) {
        Pickup pickup = lockActive(postId);
        if (!pickup.getPost().getGiver().is(caller)) throw notYours();
        pickup.confirm();
        return view(pickup, caller);
    }

    public PickupView reschedule(String postId, LocalDate date, LocalTime time, AppUser caller) {
        Pickup pickup = lockActive(postId);
        requireParty(pickup, caller);
        LocalDate day = date == null ? pickup.getPickupDate() : date;
        if (!day.equals(pickup.getPickupDate())) requireBookable(day);
        pickup.reschedule(day, time);
        return view(pickup, caller);
    }

    /** Either side can cancel. The post goes back to the feed. */
    public void cancel(String postId, AppUser caller) {
        Pickup pickup = lockActive(postId);
        requireParty(pickup, caller);
        pickup.cancel();
        pickup.getPost().move(PostStatus.RESERVED, PostStatus.POSTED);
    }

    public PickupView complete(String postId, double kg, boolean scaleUsed, Sorted sorted, List<String> proof, AppUser caller) {
        Pickup pickup = lockActive(postId);
        if (!pickup.getCollector().is(caller)) throw notYours();
        pickup.complete(kg, scaleUsed, sorted, Instant.now(clock));
        pickup.getPost().move(PostStatus.RESERVED, PostStatus.PICKED_UP);
        List<String> urls = proof == null ? List.of() : proof;
        for (int i = 0; i < urls.size(); i++) photos.save(Photo.of(Photo.Kind.PROOF, pickup.getId(), i, urls.get(i)));
        return view(pickup, caller);
    }

    public PickupView thank(String postId, String tag, AppUser caller) {
        Pickup pickup = lockActive(postId);
        if (!pickup.getPost().getGiver().is(caller)) throw notYours();
        pickup.thank(tag);
        return view(pickup, caller);
    }

    private PickupView view(Pickup pickup, AppUser caller) {
        pickups.flush();
        return PickupView.of(pickup, views.one(pickup.getPost(), caller), completedBy(pickup.getCollector()));
    }

    private int completedBy(AppUser collector) {
        return pickups.countByCollectorIdAndStatus(collector.getId(), PickupStatus.COMPLETED);
    }

    private Post lock(String postId) {
        return posts.findForUpdate(postId).orElseThrow(() -> ApiException.notFound("Post not found."));
    }

    private Pickup lockActive(String postId) {
        lock(postId);
        return pickups.findByPostIdAndStatusNot(postId, PickupStatus.CANCELLED)
                .orElseThrow(() -> ApiException.notFound("This post has no reservation."));
    }

    private void requireParty(Pickup pickup, AppUser caller) {
        if (!pickup.getCollector().is(caller) && !pickup.getPost().getGiver().is(caller)) throw notYours();
    }

    private void requireBookable(LocalDate day) {
        LocalDate today = LocalDate.now(clock);
        if (day.isBefore(today) || day.isAfter(today.plusDays(MAX_DAYS_AHEAD))) {
            throw ApiException.badRequest("INVALID_DATE", "Pick a day from today up to " + MAX_DAYS_AHEAD + " days ahead.");
        }
    }

    private static ApiException notYours() {
        return ApiException.forbidden("NOT_YOURS", "This pickup belongs to someone else.");
    }
}
