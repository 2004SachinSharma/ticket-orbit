package com.ticketorbit.dashboard.dto;

import com.ticketorbit.ticket.ticket_enum.TicketPriority;
import com.ticketorbit.ticket.ticket_enum.TicketStatus;

import java.util.EnumMap;
import java.util.List;

public record DashboardSummaryDto(
		long totalActive,
		
		EnumMap<TicketStatus, Long> countsByStatus,
		
		EnumMap<TicketPriority, Long> countsByPriority,
		
		long unassignedCount
) {

public static DashboardSummaryDto from(List<StatusCount> countStatusList, List<PriorityCount> countPriorityList) {
	EnumMap<TicketStatus, Long> ticketStatusEnumMap = new EnumMap<>(TicketStatus.class);
	
	for (TicketStatus ticketStatus : TicketStatus.values()) {
		ticketStatusEnumMap.put(ticketStatus, 0L);
	}
	
	for (StatusCount statusCount : countStatusList) {
		ticketStatusEnumMap.put(statusCount.getStatus(), statusCount.getCount());
	}
	
	EnumMap<TicketPriority, Long> ticketPriorityEnumMap = new EnumMap(TicketPriority.class);
	
	for (TicketPriority ticketPriority : TicketPriority.values()) {
		ticketPriorityEnumMap.put(ticketPriority, 0L);
	}
	
	for (PriorityCount ticketPriority : countPriorityList) {
		ticketPriorityEnumMap.put(ticketPriority.getPriority(), ticketPriority.getCount());
	}
	
	long totalActive = countStatusList.stream()
			                   .filter((status) -> ((status.getStatus() != TicketStatus.WAITING_FOR_CUSTOMER) &&
					                                        (status.getStatus() != TicketStatus.RESOLVED) &&
					                                        (status.getStatus() != TicketStatus.CLOSED)))
			                   
			                   .mapToLong(sc -> sc.getCount())
			                   .sum();
	
	long totalUnassigned = ticketStatusEnumMap.get(TicketStatus.OPEN);
	
	return new DashboardSummaryDto(totalActive, ticketStatusEnumMap, ticketPriorityEnumMap, totalUnassigned);
	
}
}
