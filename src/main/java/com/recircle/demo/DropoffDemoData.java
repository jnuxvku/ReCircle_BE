package com.recircle.demo;

import com.recircle.dropoff.DropoffRepository;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** No sample drop-offs, but a reset has to remove the ones made during the demo. */
@Component
@Order(3)
class DropoffDemoData implements DemoData {
    private final DropoffRepository dropoffs;

    DropoffDemoData(DropoffRepository dropoffs) {
        this.dropoffs = dropoffs;
    }

    @Override
    public void seed() {}

    @Override
    public void clear() {
        dropoffs.deleteAllInBatch();
    }
}
