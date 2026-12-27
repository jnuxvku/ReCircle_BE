package com.recircle.dropoff;

import com.recircle.common.ApiException;
import com.recircle.common.Numbers;
import com.recircle.pickup.Pickup;
import com.recircle.pickup.PickupRepository;
import com.recircle.pickup.PickupStatus;
import com.recircle.post.Photo;
import com.recircle.post.PhotoRepository;
import com.recircle.post.Post;
import com.recircle.post.PostRepository;
import com.recircle.post.PostStatus;
import com.recircle.user.AppUser;
import com.recircle.user.Role;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DropoffService {
    public record Item(String postId, double estKg, double finalKg, double co2) {}

    public record Result(String id, double scaleKg, double co2, List<Item> items) {}

    private final DropoffRepository dropoffs;
    private final PostRepository posts;
    private final PickupRepository pickups;
    private final PhotoRepository photos;
    private final Clock clock;

    DropoffService(DropoffRepository dropoffs, PostRepository posts, PickupRepository pickups, PhotoRepository photos, Clock clock) {
        this.dropoffs = dropoffs;
        this.posts = posts;
        this.pickups = pickups;
        this.photos = photos;
        this.clock = clock;
    }

    /** Splits the scale weight over the pickups and stores the result, so it cannot change later. {@code weighed} is null when there was no scale. */
    @Transactional
    public Result create(Double weighed, List<String> postIds, String receipt, AppUser caller) {
        caller.requireRole(Role.COLLECTOR);
        List<String> ids = postIds.stream().distinct().toList();
        List<Post> locked = posts.findAllForUpdate(ids);
        if (locked.size() != ids.size()) throw ApiException.notFound("One of the posts was not found.");

        List<Pickup> loads = pickups.findByPostIdInAndStatusNot(ids, PickupStatus.CANCELLED);
        if (loads.size() != ids.size() || loads.stream().anyMatch(p -> !p.getCollector().is(caller))) {
            throw ApiException.forbidden("NOT_YOURS", "You can only drop off your own pickups.");
        }
        if (loads.stream().anyMatch(p -> p.getStatus() != PickupStatus.COMPLETED)) {
            throw ApiException.conflict("NOT_PICKED_UP", "Complete every pickup before the drop-off.");
        }

        List<Double> estimates = loads.stream().map(Pickup::getKg).toList();
        double scaleKg = weighed != null ? weighed : Numbers.round3(estimates.stream().mapToDouble(Double::doubleValue).sum());
        Instant now = Instant.now(clock);
        String id = dropoffs.save(new Dropoff(UUID.randomUUID().toString(), caller, scaleKg, now)).getId();
        if (receipt != null) photos.save(Photo.of(Photo.Kind.RECEIPT, id, 0, receipt));

        List<Double> split = weighed != null ? Numbers.splitByEstimate(weighed, estimates) : estimates;
        List<Item> items = new ArrayList<>();
        double total = 0;
        for (int i = 0; i < loads.size(); i++) {
            Pickup p = loads.get(i);
            double kg = split.get(i);
            double co2 = p.getPost().getMaterial().co2(kg);
            p.recycle(id, kg, co2, weighed != null, now);
            p.getPost().move(PostStatus.PICKED_UP, PostStatus.RECYCLED);
            items.add(new Item(p.getPost().getId(), p.getKg(), kg, co2));
            total += co2;
        }
        return new Result(id, scaleKg, Numbers.round3(total), items);
    }
}
