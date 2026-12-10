package com.ticketorbit.dashboard.listener;

import com.ticketorbit.dashboard.dto.DashboardSummaryDto;
import com.ticketorbit.dashboard.event.TicketChangedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class DashboardCacheEvictor {

    private final RedisTemplate<String, DashboardSummaryDto> dashboardRedisTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTicketChanged(TicketChangedEvent event) {
        try {
            dashboardRedisTemplate.delete("dashboard:summary");
        } catch (Exception e) {
            log.warn("Redis evict failed, cache will expire via TTL instead", e);
        }
    }
}