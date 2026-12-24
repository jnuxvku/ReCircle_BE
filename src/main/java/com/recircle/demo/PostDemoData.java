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

/** The five posts of the Figma screens. The resident gave p1 and p4; the collector already has p1. */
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
    public void seed() {
        AppUser minhAnh = users.save(new AppUser(AppUser.DEMO_RESIDENT, "Minh Anh", Role.RESIDENT, 23, 0));
        AppUser minhKhoa = users.save(new AppUser(AppUser.DEMO_COLLECTOR, "Minh Khoa", Role.COLLECTOR, 120, 98));
        AppUser hoangNam = users.save(new AppUser("collector-2", "Hoàng Nam", Role.COLLECTOR, 41, 95));
        AppUser thuHa = users.save(new AppUser("resident-2", "Thu Hà", Role.RESIDENT, 11, 0));
        AppUser quocBao = users.save(new AppUser("resident-3", "Quốc Bảo", Role.RESIDENT, 8, 0));
        AppUser vanTai = users.save(new AppUser("resident-4", "Văn Tài", Role.RESIDENT, 14, 0));

        Post p1 = post("p1", minhAnh, Category.RECYCLABLE, Material.PET, 0.4, 12, 4, 12,
                new Post.Place("Hải Châu", "24 Lê Duẩn, Hải Châu", 16.0705, 108.2125));
        post("p2", thuHa, Category.RECYCLABLE, Material.CARDBOARD, 3.2, 8, 7, 25,
                new Post.Place("Thanh Khê", "112 Hàm Nghi, Thanh Khê", 16.0655, 108.2005));
        post("p3", quocBao, Category.RECYCLABLE, Material.PAPER, 5, 2, 2, 60,
                new Post.Place("Sơn Trà", "35 Ngô Quyền, Sơn Trà", 16.0690, 108.2340));
        post("p4", minhAnh, Category.FOOD, Material.FOOD, 1.5, 1, 1, 120,
                new Post.Place("Hải Châu", "24 Lê Duẩn, Hải Châu", 16.0560, 108.2060));
        Post p5 = post("p5", vanTai, Category.RECYCLABLE, Material.ALU, 0.45, 30, 5, 180,
                new Post.Place("Ngũ Hành Sơn", "8 Châu Thị Vĩnh Tế, Ngũ Hành Sơn", 16.0430, 108.2370));

        LocalDate today = LocalDate.now(clock);
        reserve(p1, minhKhoa, today, LocalTime.of(17, 30));
        reserve(p5, hoangNam, today, LocalTime.of(18, 30));
    }

    @Override
    public void clear() {
        pickups.deleteAllInBatch();
        favorites.deleteAllInBatch();
        photos.deleteAllInBatch();
        posts.deleteAllInBatch();
        users.deleteAllInBatch();
    }

    private Post post(String id, AppUser giver, Category cat, Material material, double kg, int qty, int saves, int minutesAgo, Post.Place place) {
        return posts.save(new Post(id, giver, null, null, cat, material, kg, qty, 0, true, place,
                Instant.now(clock).minus(Duration.ofMinutes(minutesAgo))).asSample(id, saves));
    }

    private void reserve(Post post, AppUser collector, LocalDate date, LocalTime time) {
        post.move(PostStatus.POSTED, PostStatus.RESERVED);
        posts.save(post);
        pickups.save(new Pickup(post, collector, date, time, null));
    }
}
