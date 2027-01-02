package com.ticketorbit.common.events;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class TicketKafkaEventListener {

private final KafkaTemplate<String, Object> kafkaTemplate;

@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
public void onTicketCreated(TicketCreatedEvent event) {
	var envelope = TicketEventEnvelope.of("TICKET_CREATED", event.ticketId(), event.actorId(), event);
	send("ticket.created", event.ticketId(), envelope);
}

@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
public void onTicketUpdated(TicketUpdatedEvent event) {
	var envelope = TicketEventEnvelope.of("TICKET_UPDATED", event.ticketId(), event.actorId(), event.changes());
	send("ticket.updated", event.ticketId(), envelope);
}

@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
public void onTicketMessageAdded(TicketPublicMessageAddedEvent event) {
	var envelop = TicketEventEnvelope.of("TICKET_PUBLIC_MESSAGE_ADDED", event.ticketId(), event.senderId(), event.messageId());
	send("ticket.public.message.added", event.ticketId(), envelop);
}

@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
public void onTicketMessageAdded(TicketInternalNoteAddedEvent event) {
	var envelop = TicketEventEnvelope.of("TICKET_INTERNAL_NOTE_ADDED", event.ticketId(), event.senderId(), event.messageId());
	send("ticket.internal.note.added", event.ticketId(), envelop);
}

private void send(String topic, Long ticketId, Object envelope) {
	kafkaTemplate.send(topic, String.valueOf(ticketId), envelope)
			.whenComplete((result, ex) -> {
				if (ex != null) {
					// Known gap: DB already committed, this failure means the event is lost.
					// Fix = Outbox pattern (not built yet — Section 19).
					log.error("Failed to publish to topic {} for ticket {}", topic, ticketId, ex);
				} else {
					log.info("Published to topic {} for ticket {}", topic, ticketId);
				}
			});
}
}