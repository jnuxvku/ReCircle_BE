package com.recircle;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class RecircleApplication {
    public static void main(String[] args) {
        SpringApplication.run(RecircleApplication.class, args);
    }

    /** Pickup days are local days in Da Nang. */
    @Bean
    Clock clock() {
        return Clock.system(ZoneId.of("Asia/Ho_Chi_Minh"));
    }
}
