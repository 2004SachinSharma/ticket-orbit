package com.ticketorbit.common.events;

public record TicketPublicMessageAddedEvent(Long ticketId, Long senderId, Long messageId) {}