package com.recircle.demo;

import com.recircle.pickup.Pickup;
import com.recircle.pickup.PickupRepository;
import com.recircle.post.Category;
import com.recircle.post.FavoriteRepository;
import com.recircle.post.Material;
import com.recircle.post.PhotoRepository;
import com.recircle.post.Post;
import com.recircle.post.PostRepository;
import com.recircle.post.PostStatus;
import com.recircle.user.AppUser;
import com.recircle.user.Role;
import com.recircle.user.UserRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** The five posts of the Figma screens. Whoever adds them gave p1 and p4, and collects p1 in the other role. */
@Component
@Order(1)
class PostDemoData implements DemoData {
    private final UserRepository users;
    private final PostRepository posts;
    private final PickupRepository pickups;
    private final FavoriteRepository favorites;
    private final PhotoRepository photos;
    private final Clock clock;

    PostDemoData(UserRepository users, PostRepository posts, PickupRepository pickups,
            FavoriteRepository favorites, PhotoRepository photos, Clock clock) {
        this.users = users;
        this.posts = posts;
        this.pickups = pickups;
        this.favorites = favorites;
        this.photos = photos;
        this.clock = clock;
    }

    @Override
    public void seed(AppUser resident, AppUser collector) {
        if (posts.existsById("p1")) return;
        AppUser heron = sample("collector-2", "Swift Heron 41", Role.COLLECTOR);
        AppUser lotus = sample("resident-2", "Pink Lotus 12", Role.RESIDENT);
        AppUser bamboo = sample("resident-3", "Green Bamboo 35", Role.RESIDENT);
        AppUser dolphin = sample("resident-4", "Blue Dolphin 8", Role.RESIDENT);

        Post p1 = post("p1", resident, Category.RECYCLABLE, Material.PET, 0.4, 12, 12,
                new Post.Place("Hải Châu", "24 Lê Duẩn, Hải Châu", 16.0705, 108.2125));
        post("p2", lotus, Category.RECYCLABLE, Material.CARDBOARD, 3.2, 8, 25,
                new Post.Place("Thanh Khê", "112 Hàm Nghi, Thanh Khê", 16.0655, 108.2005));
        post("p3", bamboo, Category.RECYCLABLE, Material.PAPER, 5, 2, 60,
                new Post.Place("Sơn Trà", "35 Ngô Quyền, Sơn Trà", 16.0690, 108.2340));
        post("p4", resident, Category.FOOD, Material.FOOD, 1.5, 1, 120,
                new Post.Place("Hải Châu", "24 Lê Duẩn, Hải Châu", 16.0560, 108.2060));
        Post p5 = post("p5", dolphin, Category.RECYCLABLE, Material.ALU, 0.45, 30, 180,
                new Post.Place("Ngũ Hành Sơn", "8 Châu Thị Vĩnh Tế, Ngũ Hành Sơn", 16.0430, 108.2370));

        LocalDate today = LocalDate.now(clock);
        reserve(p1, collector, today, LocalTime.of(17, 30));
        reserve(p5, heron, today, LocalTime.of(18, 30));
    }

    @Override
    public void clear() {
        pickups.deleteAllInBatch();
        favorites.deleteAllInBatch();
        photos.deleteAllInBatch();
        posts.deleteAllInBatch();
    }

    private Post post(String id, AppUser giver, Category cat, Material material, double kg, int qty, int minutesAgo, Post.Place place) {
        return posts.save(new Post(id, giver, null, null, cat, material, kg, qty, 0, true, place,
                Instant.now(clock).minus(Duration.ofMinutes(minutesAgo))).asSample(id));
    }

    private AppUser sample(String id, String name, Role role) {
        return users.save(new AppUser(id, name, role, null));
    }

    private void reserve(Post post, AppUser collector, LocalDate date, LocalTime time) {
        post.move(PostStatus.POSTED, PostStatus.RESERVED);
        posts.save(post);
        pickups.save(new Pickup(post, collector, date, time, null));
    }
}
