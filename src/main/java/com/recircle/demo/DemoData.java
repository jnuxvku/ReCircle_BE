package com.recircle.demo;

/** One feature's sample data. Implementations run in {@code @Order}, and are cleared in reverse. */
public interface DemoData {
    /** Adds the samples that are not there yet; never touches other data. */
    void seed();

    void clear();
}
