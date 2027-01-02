package com.ticketorbit.common.events;

import java.util.List;

public record TicketUpdatedEvent(Long ticketId, Long actorId, List<FieldChange> changes) {}