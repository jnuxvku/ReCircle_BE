package com.recircle.demo;

import com.recircle.user.AppUser;
import com.recircle.user.Role;
import com.recircle.user.UserRepository;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Only exists while recircle.demo is true, and needs the admin password: both calls act on everyone's data. */
@RestController
@ConditionalOnProperty("recircle.demo")
class DemoController {
    private final List<DemoData> data;
    private final UserRepository users;
    private final TransactionTemplate tx;

    DemoController(List<DemoData> data, UserRepository users, TransactionTemplate tx) {
        this.data = data;
        this.users = users;
        this.tx = tx;
    }

    /** Deletes every post, pickup, drop-off and review. Accounts stay, so nobody is signed out. */
    @PostMapping("/demo/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    synchronized void reset() {
        tx.executeWithoutResult(s -> data.reversed().forEach(DemoData::clear));
    }

    /** Adds the sample posts and reviews, for a presentation. Calling it twice changes nothing. */
    @PostMapping("/demo/samples")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    synchronized void addSamples(AppUser caller) {
        tx.executeWithoutResult(s -> {
            AppUser resident = users.findByKeyHashAndRole(caller.getKeyHash(), Role.RESIDENT).orElseThrow();
            AppUser collector = users.findByKeyHashAndRole(caller.getKeyHash(), Role.COLLECTOR).orElseThrow();
            data.forEach(d -> d.seed(resident, collector));
        });
    }
}
