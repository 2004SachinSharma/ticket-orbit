package com.ticketorbit.common.events;

public record TicketInternalNoteAddedEvent(Long ticketId, Long senderId, Long messageId) {
}
