package com.ticketorbit.ticket.ticket_enum;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TicketStatusTest {

private static final Set<Pair> ALLOWED = Set.of(
		new Pair(TicketStatus.OPEN, TicketStatus.ASSIGNED),
		new Pair(TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS),
		new Pair(TicketStatus.IN_PROGRESS, TicketStatus.WAITING_FOR_CUSTOMER),
		new Pair(TicketStatus.WAITING_FOR_CUSTOMER, TicketStatus.IN_PROGRESS),
		new Pair(TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED),
		new Pair(TicketStatus.RESOLVED, TicketStatus.CLOSED),
		new Pair(TicketStatus.RESOLVED, TicketStatus.IN_PROGRESS)
);

static List<Pair> allPairs() {
	List<Pair> pairs = new ArrayList<>();
	for (TicketStatus from : TicketStatus.values()) {
		for (TicketStatus to : TicketStatus.values()) {
			pairs.add(new Pair(from, to));
		}
	}
	return pairs; // 36 pairs (6 x 6)
}

@ParameterizedTest
@MethodSource("allPairs")
void allowedTransitionsReturnTrue(Pair pair) {
	boolean expected = ALLOWED.contains(pair);
	assertThat(pair.from().canTransitionTo(pair.to()))
			.as("%s -> %s", pair.from(), pair.to())
			.isEqualTo(expected);
}

record Pair(TicketStatus from, TicketStatus to) {}
}