package com.recircle.post;

import com.recircle.user.AppUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/posts")
class PostController {
    private final PostService service;

    PostController(PostService service) {
        this.service = service;
    }

    @GetMapping
    List<PostView> feed(AppUser caller,
            @RequestParam(defaultValue = "" + PostViews.DEFAULT_LAT) double lat,
            @RequestParam(defaultValue = "" + PostViews.DEFAULT_LNG) double lng,
            @RequestParam(required = false) Integer radius) {
        return service.feed(caller, lat, lng, radius);
    }

    @GetMapping("/mine")
    List<PostView> mine(AppUser caller) {
        return service.mine(caller);
    }

    @GetMapping("/{id}")
    PostView get(@PathVariable String id, AppUser caller) {
        return service.get(id, caller);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PostView create(@Valid @RequestBody NewPost body, AppUser caller) {
        return service.create(body, caller);
    }

    @PostMapping("/{id}/favorite")
    PostView save(@PathVariable String id, AppUser caller) {
        return service.favorite(id, true, caller);
    }

    @DeleteMapping("/{id}/favorite")
    PostView unsave(@PathVariable String id, AppUser caller) {
        return service.favorite(id, false, caller);
    }
}
