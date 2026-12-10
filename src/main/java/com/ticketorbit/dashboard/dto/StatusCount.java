package com.ticketorbit.dashboard.dto;

import com.ticketorbit.ticket.ticket_enum.TicketStatus;

// Projection interfaces
public interface StatusCount {
TicketStatus getStatus();
Long getCount();
}
