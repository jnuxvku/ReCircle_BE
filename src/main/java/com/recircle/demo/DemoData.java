package com.recircle.demo;

/** One feature's sample data. Implementations run in {@code @Order}, and are cleared in reverse. */
public interface DemoData {
    void seed();

    void clear();
}
