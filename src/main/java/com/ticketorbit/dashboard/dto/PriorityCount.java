package com.ticketorbit.dashboard.dto;

import com.ticketorbit.ticket.ticket_enum.TicketPriority;

public interface PriorityCount {
TicketPriority getPriority();
Long getCount();
}
