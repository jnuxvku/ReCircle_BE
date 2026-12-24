package com.recircle.review;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.recircle.common.ApiException;
import com.recircle.post.Category;
import com.recircle.post.Material;
import com.recircle.post.Photo;
import com.recircle.post.PhotoRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** DEMO ONLY: /admin has no access control until the login method is decided. */
@RestController
@Transactional
class ReviewController {
    // SAMPLE history, so the numbers match the Figma screen
    private static final int BASE_PENDING = 21;
    private static final int BASE_REVIEWED = 312;
    private static final int BASE_CORRECT = 271;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Item(String id, String titleKey, String photo, int confidence, Category cat, Material material, boolean answered) {}

    record Queue(long pending, long reviewed, int accuracy, List<Item> items) {}

    record NewReview(@NotNull @Min(0) @Max(100) Integer confidence, String photo) {}

    record Decision(@NotNull Boolean correct, Category label) {}

    private final ReviewRepository reviews;
    private final PhotoRepository photos;
    private final Clock clock;

    ReviewController(ReviewRepository reviews, PhotoRepository photos, Clock clock) {
        this.reviews = reviews;
        this.photos = photos;
        this.clock = clock;
    }

    /** "Not sure? Send to a reviewer" */
    @PostMapping("/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    void submit(@Valid @RequestBody NewReview body) {
        Review r = reviews.save(new Review(
                UUID.randomUUID().toString(), null, body.confidence(), Category.OTHER, Material.OTHER, false, Instant.now(clock)));
        if (body.photo() != null) photos.save(Photo.of(Photo.Kind.REVIEW, r.getId(), 0, body.photo()));
    }

    @GetMapping("/admin/reviews")
    Queue queue() {
        List<Review> pending = reviews.findByAiCorrectIsNullOrderByCreatedAtDesc();
        Map<String, String> photoIds = photos.findRefs(Photo.Kind.REVIEW, pending.stream().map(Review::getId).toList()).stream()
                .collect(Collectors.toMap(PhotoRepository.Ref::refId, PhotoRepository.Ref::id));
        long correct = BASE_CORRECT + reviews.countByAiCorrect(true);
        long reviewed = BASE_REVIEWED + reviews.countByAiCorrect(true) + reviews.countByAiCorrect(false);
        return new Queue(BASE_PENDING + pending.size(), reviewed, (int) Math.round(100.0 * correct / reviewed),
                pending.stream().map(r -> new Item(r.getId(), r.getTitleKey(),
                        photoIds.containsKey(r.getId()) ? "/photos/" + photoIds.get(r.getId()) : null,
                        r.getConfidence(), r.getCat(), r.getMaterial(), r.isAnswered())).toList());
    }

    @PostMapping("/admin/reviews/{id}")
    Queue decide(@PathVariable String id, @Valid @RequestBody Decision body) {
        Review review = reviews.findForUpdate(id).orElseThrow(() -> ApiException.notFound("Review not found."));
        review.decide(body.correct(), body.label());
        reviews.flush();
        return queue();
    }
}
