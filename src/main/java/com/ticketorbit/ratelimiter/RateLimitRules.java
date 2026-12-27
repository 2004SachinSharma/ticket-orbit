package com.ticketorbit.ratelimiter;

import io.github.bucket4j.Bandwidth;

import java.time.Duration;

public final class RateLimitRules {
    private RateLimitRules() {}

    public static Bandwidth loginLimit() {
        return Bandwidth.builder().capacity(5).refillIntervally(10, Duration.ofMinutes(1)).build();
    }

    public static Bandwidth createTicketLimit() {
        return Bandwidth.builder().capacity(10).refillIntervally(10, Duration.ofMinutes(1)).build();
    }

    public static Bandwidth generalLimit() {
        return Bandwidth.builder().capacity(100).refillIntervally(100, Duration.ofMinutes(1)).build();
    }
}