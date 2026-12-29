package com.swapanbhowmik.myblog.engagement;

import com.swapanbhowmik.myblog.platform.RateLimiter;
import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class EngagementApplication {
    public static void main(String[] args) {
        SpringApplication.run(EngagementApplication.class, args);
    }

    @Bean
    RateLimiter submissionLimiter(
            @Value("${myblog.submissions.max-per-visitor}") int limit,
            @Value("${myblog.submissions.window}") Duration window,
            Clock clock) {
        return new RateLimiter(limit, window, clock);
    }
}
