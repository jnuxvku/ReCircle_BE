package com.recircle.demo;

import com.recircle.post.Category;
import com.recircle.post.Material;
import com.recircle.review.Review;
import com.recircle.review.ReviewRepository;
import com.recircle.user.AppUser;
import java.time.Clock;
import java.time.Instant;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
class ReviewDemoData implements DemoData {
    private final ReviewRepository reviews;
    private final Clock clock;

    ReviewDemoData(ReviewRepository reviews, Clock clock) {
        this.reviews = reviews;
        this.clock = clock;
    }

    @Override
    public void seed(AppUser resident, AppUser collector) {
        if (reviews.existsById("r1")) return;
        Instant now = Instant.now(clock);
        reviews.save(new Review("r1", "admin.i1", 52, Category.RECYCLABLE, Material.PET, true, now));
        reviews.save(new Review("r2", "admin.i2", 64, Category.RECYCLABLE, Material.PAPER, false, now.minusSeconds(60)));
        reviews.save(new Review("r3", "admin.i3", 71, Category.OTHER, Material.OTHER, false, now.minusSeconds(120)));
    }

    @Override
    public void clear() {
        reviews.deleteAllInBatch();
    }
}
