package com.ticketorbit.common.events;

import java.time.Instant;
import java.util.UUID;

public record TicketEventEnvelope<T>(
        UUID eventId,
        String eventType,
        int version,
        Long ticketId,
        Long actorId,
        Instant occurredAt,
        T payload
) {
    public static <T> TicketEventEnvelope<T> of(String eventType, Long ticketId, Long actorId, T payload) {
        return new TicketEventEnvelope<>(UUID.randomUUID(), eventType, 1, ticketId, actorId, Instant.now(), payload);
    }
}