package com.recircle.dropoff;

import com.recircle.user.AppUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class DropoffController {
    /** Without {@code scaleKg} nothing was weighed, and the estimates are kept. */
    record Body(
            @DecimalMin("0.01") @DecimalMax("5000") Double scaleKg,
            @NotEmpty @Size(max = 100) List<@NotBlank String> postIds,
            String receipt) {}

    private final DropoffService service;

    DropoffController(DropoffService service) {
        this.service = service;
    }

    @PostMapping("/dropoffs")
    @ResponseStatus(HttpStatus.CREATED)
    DropoffService.Result create(@Valid @RequestBody Body b, AppUser caller) {
        return service.create(b.scaleKg(), b.postIds(), b.receipt(), caller);
    }
}
