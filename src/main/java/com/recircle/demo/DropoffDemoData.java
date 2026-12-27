package com.recircle.demo;

import com.recircle.dropoff.DropoffRepository;
import com.recircle.user.AppUser;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** No sample drop-offs, but clearing has to remove the ones made in the app. */
@Component
@Order(3)
class DropoffDemoData implements DemoData {
    private final DropoffRepository dropoffs;

    DropoffDemoData(DropoffRepository dropoffs) {
        this.dropoffs = dropoffs;
    }

    @Override
    public void seed(AppUser resident, AppUser collector) {}

    @Override
    public void clear() {
        dropoffs.deleteAllInBatch();
    }
}
