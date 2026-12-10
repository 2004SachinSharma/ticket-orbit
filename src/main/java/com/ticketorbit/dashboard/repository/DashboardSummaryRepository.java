package com.ticketorbit.dashboard.repository;

import com.ticketorbit.dashboard.dto.PriorityCount;
import com.ticketorbit.dashboard.dto.StatusCount;
import com.ticketorbit.ticket.entity.Ticket;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DashboardSummaryRepository extends JpaRepository<Ticket, Long> {

	
	@Query("SELECT t.status as status, COUNT(t) as count from Ticket t GROUP BY t.status")
	List<StatusCount> countAllByStatus();
	
	@Query("SELECT t.priority as priority, COUNT(t) as count from Ticket t GROUP BY t.priority")
	List<PriorityCount> countAllByPriority();

}
