package com.recircle.user;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Accounts without a sign-up: the app asks for one the first time it is used on a device. */
@RestController
@Transactional
class AccountController {
    private static final String NO_CONTROL_CHARS = "\\P{Cntrl}*";

    /** One nickname per role, so the two sides of a one-phone demo can be told apart. */
    record NewAccount(
            @NotBlank @Size(max = AppUser.MAX_NAME) @Pattern(regexp = NO_CONTROL_CHARS) String resident,
            @NotBlank @Size(max = AppUser.MAX_NAME) @Pattern(regexp = NO_CONTROL_CHARS) String collector) {}

    /** The only time the key leaves the server. */
    record Created(String key) {}

    record Rename(@NotBlank @Size(max = AppUser.MAX_NAME) @Pattern(regexp = NO_CONTROL_CHARS) String name) {}

    record Me(String name) {}

    private final UserRepository users;

    AccountController(UserRepository users) {
        this.users = users;
    }

    @PostMapping("/accounts")
    @ResponseStatus(HttpStatus.CREATED)
    Created create(@Valid @RequestBody NewAccount body) {
        String key = AccountKey.create();
        String hash = AccountKey.hash(key);
        users.save(new AppUser(UUID.randomUUID().toString(), body.resident().strip(), Role.RESIDENT, hash));
        users.save(new AppUser(UUID.randomUUID().toString(), body.collector().strip(), Role.COLLECTOR, hash));
        return new Created(key);
    }

    @GetMapping("/me")
    Me me(AppUser caller) {
        return new Me(caller.getName());
    }

    @PatchMapping("/me")
    Me rename(@Valid @RequestBody Rename body, AppUser caller) {
        caller.rename(body.name().strip());
        return new Me(users.save(caller).getName());
    }
}
