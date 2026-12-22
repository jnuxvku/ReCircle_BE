package com.recircle.post;

import com.recircle.common.ApiException;
import java.time.Duration;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PhotoController {
    private final PhotoRepository photos;

    PhotoController(PhotoRepository photos) {
        this.photos = photos;
    }

    @GetMapping("/photos/{id}")
    ResponseEntity<byte[]> get(@PathVariable String id) {
        Photo photo = photos.findById(id)
                .filter(p -> p.getKind() == Photo.Kind.SHARE || p.getKind() == Photo.Kind.REVIEW)
                .orElseThrow(() -> ApiException.notFound("Photo not found."));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)))
                .body(photo.getData());
    }
}
