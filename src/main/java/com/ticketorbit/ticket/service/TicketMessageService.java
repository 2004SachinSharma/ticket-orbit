package com.ticketorbit.ticket.service;

import com.ticketorbit.auth.exception.ResourceNotFoundException;
import com.ticketorbit.common.events.TicketInternalNoteAddedEvent;
import com.ticketorbit.common.events.TicketPublicMessageAddedEvent;
import com.ticketorbit.common.utility.ApplicationUtils;
import com.ticketorbit.ticket.dto.TicketMessageRequestDto;
import com.ticketorbit.ticket.dto.TicketMessageResponseDto;
import com.ticketorbit.ticket.entity.Ticket;
import com.ticketorbit.ticket.entity.TicketMessage;
import com.ticketorbit.ticket.repository.TicketMessageRepository;
import com.ticketorbit.ticket.repository.TicketRepository;
import com.ticketorbit.ticket.ticket_enum.TicketMessageType;
import com.ticketorbit.ticket.ticket_enum.TicketStatus;
import com.ticketorbit.user.entity.Role;
import com.ticketorbit.user.entity.User;
import com.ticketorbit.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class TicketMessageService {

private final TicketMessageRepository ticketMessageRepository;
private final TicketRepository ticketRepository;
private final UserRepository userRepository;
private final ApplicationUtils applicationUtils;
private final ApplicationEventPublisher eventPublisher;

public TicketMessageResponseDto sendMessage(Long ticketId, TicketMessageRequestDto request) {
	
	Ticket ticket = applicationUtils.getTicketById(ticketId);
	
	
	// Get the authenticated user's ID from the JWT security context.
	User sender = applicationUtils.getCurrentAuthUser();
	Long userId = sender.getId();
	Role role = sender.getRole();
	
	// CUSTOMER can access only their own ticket.
	if (role == Role.CUSTOMER &&
			    !Objects.equals(ticket.getCreatedBy().getId(), userId)) {
		throw new ResourceNotFoundException("Ticket not found");
	}
	
	// AGENT can access only tickets assigned to them.
	if (role == Role.AGENT &&
			    (ticket.getAssignedTo() == null ||
					     !Objects.equals(ticket.getAssignedTo().getId(), userId))) {
		throw new ResourceNotFoundException("Ticket not found");
	}
	
	// Customers cannot create internal notes.
	if (request.type() == TicketMessageType.INTERNAL_NOTE &&
			    role == Role.CUSTOMER) {
		throw new AccessDeniedException(
				"Customers cannot create internal notes");
	}
	
	//As soon the customer messages in WAITING_FOR_CUSTOMER status, the ticket out of WAITING_FOR_CUSTOMER back into IN_PROGRESS.
	if (role == Role.CUSTOMER && ticket.getStatus() == TicketStatus.WAITING_FOR_CUSTOMER) {
		ticket.setStatus(TicketStatus.IN_PROGRESS);
		ticketRepository.save(ticket);
	}
	
	TicketMessage message = new TicketMessage();
	message.setTicket(ticket);
	message.setSender(sender);
	message.setBody(request.body().trim());
	message.setType(request.type());
	TicketMessage ticketMessage = ticketMessageRepository.save(message);
	
	if (ticketMessage.getType() == TicketMessageType.INTERNAL_NOTE) {
		
		eventPublisher.publishEvent(new TicketInternalNoteAddedEvent(ticket.getId(),
				ticketMessage.getSender().getId(),
				ticketMessage.getId()));
		
	}
	if (ticketMessage.getType() == TicketMessageType.PUBLIC) {
		eventPublisher.publishEvent(new TicketPublicMessageAddedEvent(ticket.getId(),
				ticketMessage.getSender().getId(),
				ticketMessage.getId()));
	}
	return TicketMessageResponseDto.from(ticketMessage);
}

@Transactional(readOnly = true)
public List<TicketMessageResponseDto> getMessages(Long ticketId) {
	// 1. Fetch ticket
	Ticket ticket = applicationUtils.getTicketById(ticketId);
	
	User user = applicationUtils.getCurrentAuthUser();
	Long userId = user.getId();
	Role role = user.getRole();
	
	if (role == Role.CUSTOMER && !Objects.equals(ticket.getCreatedBy().getId(), userId)) {
		throw new ResourceNotFoundException("Ticket not found");
	}
	
	List<TicketMessage> ticketMessagesList = ticketMessageRepository.findByTicketIdOrderByCreatedAtAsc(ticketId);
	
	if (role == Role.CUSTOMER) {
		return ticketMessagesList.stream()
				       .filter(message -> message.getType() == TicketMessageType.PUBLIC)
				       .map(TicketMessageResponseDto::from)
				       .collect(Collectors.toList());
		
	}
	
	
	// Agent receive public messages and internal notes, over a check.
	if (role == Role.AGENT && (ticket.getAssignedTo() == null || !Objects.equals(ticket.getAssignedTo().getId(), userId))) {
		throw new ResourceNotFoundException("Ticket not found");
	}
	
	//At last if all is fine for Agent then the below one is returned for them!
	//Along with it the same is for Admin, they receive public messages and internal notes, no any check over the id.
	
	return ticketMessagesList.stream()
			       .map(TicketMessageResponseDto::from)
			       .collect(Collectors.toList());
	
}
}