package com.recircle.demo;

import com.recircle.user.AppUser;

/** One feature's sample data. Implementations run in {@code @Order}, and are cleared in reverse. */
public interface DemoData {
    /** Adds the samples that are not there yet; never touches other data. Some belong to whoever asked for them. */
    void seed(AppUser resident, AppUser collector);

    void clear();
}
