package com.ticketorbit.dashboard.service;

import com.ticketorbit.dashboard.dto.CachedResponseDto;
import com.ticketorbit.dashboard.dto.DashboardSummaryDto;
import com.ticketorbit.dashboard.repository.DashboardSummaryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private RedisTemplate<String, DashboardSummaryDto> dashboardRedisTemplate;
    @Mock private ValueOperations<String, DashboardSummaryDto> valueOps;
    @Mock private DashboardSummaryRepository repository;
    @InjectMocks
    private DashboardService dashboardService;

    @BeforeEach
    void setUp() {
        lenient().when(dashboardRedisTemplate.opsForValue()).thenReturn(valueOps);
    }

    @Test
    void firstCall_isMiss_queriesDbAndCaches() {
        when(valueOps.get("dashboard:summary")).thenReturn(null); // cache empty
        when(repository.countAllByStatus()).thenReturn(List.of());
        when(repository.countAllByPriority()).thenReturn(List.of());
        
        CachedResponseDto<DashboardSummaryDto> result = dashboardService.getDashboardSummaryWithCacheInfo();

        assertThat(result.hit()).isFalse();
        verify(valueOps).set(eq("dashboard:summary"), any(), eq(Duration.ofSeconds(60)));
    }

    @Test
    void secondCall_isHit_skipsDb() {
        DashboardSummaryDto cached = new DashboardSummaryDto(5, null, null, 2);
        when(valueOps.get("dashboard:summary")).thenReturn(cached);

        CachedResponseDto<DashboardSummaryDto> result = dashboardService.getDashboardSummaryWithCacheInfo();

        assertThat(result.hit()).isTrue();
        verifyNoInteractions(repository); // DB touch hi nahi hua
    }

    @Test
    void redisDown_failsOpen_servesFromDb() {
        when(valueOps.get("dashboard:summary")).thenThrow(new RedisConnectionFailureException("down"));
        when(repository.countAllByStatus()).thenReturn(List.of());
        when(repository.countAllByPriority()).thenReturn(List.of());
        
        CachedResponseDto<DashboardSummaryDto> result = dashboardService.getDashboardSummaryWithCacheInfo();

        assertThat(result.data()).isNotNull(); // crash nahi hua, DB se mila
    }
}