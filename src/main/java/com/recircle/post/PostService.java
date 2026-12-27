package com.recircle.post;

import com.recircle.common.ApiException;
import com.recircle.user.AppUser;
import com.recircle.user.Role;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PostService {
    private final PostRepository posts;
    private final FavoriteRepository favorites;
    private final PhotoRepository photos;
    private final PostViews views;
    private final Clock clock;

    PostService(PostRepository posts, FavoriteRepository favorites, PhotoRepository photos, PostViews views, Clock clock) {
        this.posts = posts;
        this.favorites = favorites;
        this.photos = photos;
        this.views = views;
        this.clock = clock;
    }

    /** Posts that are still out there: picked-up and recycled ones drop off the feed. */
    @Transactional(readOnly = true)
    public List<PostView> feed(AppUser caller, double lat, double lng, Integer radiusM) {
        List<Post> open = posts.findByStatusInOrderByCreatedAtDesc(List.of(PostStatus.POSTED, PostStatus.RESERVED));
        return views.all(open, caller, lat, lng).stream().filter(p -> radiusM == null || p.distM() <= radiusM).toList();
    }

    @Transactional(readOnly = true)
    public List<PostView> mine(AppUser caller) {
        return views.all(posts.findByGiverIdOrderByCreatedAtDesc(caller.getId()), caller, PostViews.DEFAULT_LAT, PostViews.DEFAULT_LNG);
    }

    @Transactional(readOnly = true)
    public PostView get(String id, AppUser caller) {
        return views.one(find(id), caller);
    }

    public PostView create(NewPost d, AppUser caller) {
        caller.requireRole(Role.RESIDENT);
        if (d.cat() == Category.HAZARD) {
            throw ApiException.badRequest("NOT_FOR_PICKUP", "Hazardous items cannot be posted for pickup.");
        }
        if ((d.windowFrom() == null) != (d.windowTo() == null) || (d.windowFrom() != null && !d.windowFrom().isBefore(d.windowTo()))) {
            throw ApiException.badRequest("INVALID_WINDOW", "The pickup window must have a start and a later end.");
        }
        Post post = posts.save(new Post(UUID.randomUUID().toString(), caller, d.title().strip(), d.desc(), d.cat(), d.material(),
                d.kg(), d.qty(), d.windowIdx(), d.door(),
                new Post.Place(d.area(), d.address(), d.lat(), d.lng()), Instant.now(clock)).withWindow(d.windowFrom(), d.windowTo()));
        List<String> urls = d.photos() == null ? List.of() : d.photos();
        for (int i = 0; i < urls.size(); i++) photos.save(Photo.of(Photo.Kind.SHARE, post.getId(), i, urls.get(i)));
        return views.one(post, caller);
    }

    public PostView favorite(String id, boolean on, AppUser caller) {
        Post post = find(id);
        String key = Favorite.key(id, caller.getId());
        if (on) favorites.save(new Favorite(id, caller.getId()));
        else if (favorites.existsById(key)) favorites.deleteById(key);
        favorites.flush();
        return views.one(post, caller);
    }

    private Post find(String id) {
        return posts.findById(id).orElseThrow(() -> ApiException.notFound("Post not found."));
    }
}
