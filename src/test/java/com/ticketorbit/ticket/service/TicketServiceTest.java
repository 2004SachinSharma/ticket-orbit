//package com.ticketorbit.ticket.service;
//
//import com.ticketorbit.auth.exception.ResourceNotFoundException;
//import com.ticketorbit.ticket.entity.Ticket;
//import com.ticketorbit.ticket.repository.TicketRepository;
//import com.ticketorbit.user.entity.Role;
//import com.ticketorbit.user.entity.User;
//import com.ticketorbit.common.exception.GlobalExceptionHandler;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.mockito.InjectMocks;
//import org.mockito.Mock;
//import org.mockito.junit.jupiter.MockitoExtension;
//
//import java.util.Optional;
//
//import static org.assertj.core.api.Assertions.assertThat;
//import static org.assertj.core.api.Assertions.assertThatThrownBy;
//import static org.mockito.Mockito.when;
//
//@ExtendWith(MockitoExtension.class)
//class TicketServiceTest {
//
//@Mock
//private TicketRepository ticketRepository;
//
//@Mock
//private GlobalExceptionHandler globalExceptionHandler;
//
//@InjectMocks
//private TicketService ticketService;
//
//private User owner;       // customer who created the ticket
//private User assignee;    // agent the ticket is assigned to
//private User otherAgent;  // agent NOT assigned to this ticket
//private User otherCustomer; // customer who did NOT create this ticket
//private User admin;
//private Ticket ticket;
//
//@BeforeEach
//void setUp() {
//	owner = userWithRole(1L, Role.CUSTOMER);
//	assignee = userWithRole(2L, Role.AGENT);
//	otherAgent = userWithRole(3L, Role.AGENT);
//	otherCustomer = userWithRole(4L, Role.CUSTOMER);
//	admin = userWithRole(5L, Role.ADMIN);
//
//	ticket = new Ticket();
//	ticket.setId(100L);
//	ticket.setCreatedBy(owner);
//	ticket.setAssignedTo(assignee);
//
//	when(ticketRepository.findById(100L)).thenReturn(Optional.of(ticket));
//}
//
//@Test
//void agentNotAssigneeGetsResourceNotFound() {
//	assertThatThrownBy(() -> ticketService.getTicketOrThrow(100L, otherAgent))
//			.isInstanceOf(ResourceNotFoundException.class);
//}
//
//@Test
//void customerNotOwnerGetsResourceNotFound() {
//	assertThatThrownBy(() -> ticketService.getTicketOrThrow(100L, otherCustomer))
//			.isInstanceOf(ResourceNotFoundException.class);
//}
//
//@Test
//void assignedAgentIsAllowed() {
//	Ticket result = ticketService.getTicketOrThrow(100L, assignee);
//	assertThat(result.getId()).isEqualTo(100L);
//}
//
//@Test
//void ownerCustomerIsAllowed() {
//	Ticket result = ticketService.getTicketOrThrow(100L, owner);
//	assertThat(result.getId()).isEqualTo(100L);
//}
//
//@Test
//void adminIsAlwaysAllowed() {
//	Ticket result = ticketService.getTicketOrThrow(100L, admin);
//	assertThat(result.getId()).isEqualTo(100L);
//}
//
//private User userWithRole(Long id, Role role) {
//	User user = new User();
//	user.setId(id);
//	user.setRole(role);
//	return user;
//}
//}