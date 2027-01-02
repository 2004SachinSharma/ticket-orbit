package com.ticketorbit.common.events;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

private NewTopic topic(String name) {
	return TopicBuilder.name(name)
			       .partitions(3)
			       .replicas(1)
			       .build();
}

@Bean
public NewTopic ticketCreatedTopic() {
	return topic("ticket.created");
}

@Bean
public NewTopic ticketUpdatedTopic() {
	return topic("ticket.updated");
}

@Bean
public NewTopic ticketMessageAddedTopic() {
	return topic("ticket.public.message.added");
}

@Bean
public NewTopic ticketInternalNoteAddedTopic() {
	return topic("ticket.internal.note.added");
}

@Bean
public NewTopic ticketEscalatedTopic() {
	return topic("ticket.escalated");
}
}