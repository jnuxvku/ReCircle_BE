package com.recircle.demo;

import com.recircle.user.AppUser;
import com.recircle.user.UserRepository;
import java.util.List;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Only exists while recircle.demo is true. The reset deletes everything, for every visitor. */
@RestController
@ConditionalOnProperty("recircle.demo")
class DemoController implements SmartInitializingSingleton {
    private final List<DemoData> data;
    private final UserRepository users;
    private final TransactionTemplate tx;

    DemoController(List<DemoData> data, UserRepository users, TransactionTemplate tx) {
        this.data = data;
        this.users = users;
        this.tx = tx;
    }

    /** Runs before the server takes requests, so nobody sees a server without accounts. */
    @Override
    public void afterSingletonsInstantiated() {
        if (!users.existsById(AppUser.DEMO_RESIDENT)) tx.executeWithoutResult(s -> data.forEach(DemoData::seed));
    }

    @PostMapping("/demo/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    synchronized void reset() {
        tx.executeWithoutResult(s -> {
            data.reversed().forEach(DemoData::clear);
            data.forEach(DemoData::seed);
        });
    }
}
