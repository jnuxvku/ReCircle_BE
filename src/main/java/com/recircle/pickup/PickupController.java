package com.recircle.pickup;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.recircle.user.AppUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Pickups are addressed by post id: a post has at most one active pickup. */
@RestController
class PickupController {
    record ReserveBody(LocalDate date, @NotNull @JsonFormat(pattern = "HH:mm") LocalTime time, @Size(max = 500) String message) {}

    record RescheduleBody(LocalDate date, @NotNull @JsonFormat(pattern = "HH:mm") LocalTime time) {}

    record CompleteBody(
            @NotNull @DecimalMin("0.01") @DecimalMax("500") Double kg, Boolean scaleUsed,
            @NotNull Sorted sorted, @Size(max = 5) List<String> photos) {}

    record ThanksBody(@NotNull @Pattern(regexp = "onTime|friendly|careful") String tag) {}

    private final PickupService service;

    PickupController(PickupService service) {
        this.service = service;
    }

    @GetMapping("/pickups")
    List<PickupView> list(AppUser caller) {
        return service.list(caller);
    }

    @PostMapping("/posts/{postId}/reserve")
    @ResponseStatus(HttpStatus.CREATED)
    PickupView reserve(@PathVariable String postId, @Valid @RequestBody ReserveBody b, AppUser caller) {
        return service.reserve(postId, b.date(), b.time(), b.message(), caller);
    }

    @PostMapping("/pickups/{postId}/confirm")
    PickupView confirm(@PathVariable String postId, AppUser caller) {
        return service.confirm(postId, caller);
    }

    @PatchMapping("/pickups/{postId}")
    PickupView reschedule(@PathVariable String postId, @Valid @RequestBody RescheduleBody b, AppUser caller) {
        return service.reschedule(postId, b.date(), b.time(), caller);
    }

    @DeleteMapping("/pickups/{postId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancel(@PathVariable String postId, AppUser caller) {
        service.cancel(postId, caller);
    }

    @PostMapping("/pickups/{postId}/complete")
    PickupView complete(@PathVariable String postId, @Valid @RequestBody CompleteBody b, AppUser caller) {
        return service.complete(postId, b.kg(), Boolean.TRUE.equals(b.scaleUsed()), b.sorted(), b.photos(), caller);
    }

    @PostMapping("/pickups/{postId}/thanks")
    PickupView thank(@PathVariable String postId, @Valid @RequestBody ThanksBody b, AppUser caller) {
        return service.thank(postId, b.tag(), caller);
    }
}
