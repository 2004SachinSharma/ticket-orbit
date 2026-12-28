package com.ticketorbit.dashboard.service;

import com.ticketorbit.dashboard.dto.CachedResponseDto;
import com.ticketorbit.dashboard.dto.DashboardSummaryDto;
import com.ticketorbit.dashboard.dto.PriorityCount;
import com.ticketorbit.dashboard.dto.StatusCount;
import com.ticketorbit.dashboard.repository.DashboardSummaryRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardService {

private final DashboardSummaryRepository dashboardSummaryRepository;

private final RedisTemplate<String, DashboardSummaryDto> redisTemplate;
public CachedResponseDto<DashboardSummaryDto> getDashboardSummaryWithCacheInfo() {
	String cacheKey = "dashboard:summary";
	
	try {
		
		DashboardSummaryDto cachedDashboardSummary = redisTemplate.opsForValue().get(cacheKey);
		if (cachedDashboardSummary != null) {
			return new CachedResponseDto<>(cachedDashboardSummary,true);
		}
		
	} catch (Exception e) {
		log.warn("Redis read failed, falling back to DB", e);
		
	}
	
	DashboardSummaryDto fresh = buildFromDatabase(); // MISS → query Postgres
	
	try {
		
		redisTemplate.opsForValue().set(cacheKey, fresh, Duration.ofSeconds(60)); // TTL 60s
		
	} catch (Exception e) {
		
		log.warn("Redis write failed, continuing without cache", e);
	}
	
	return new CachedResponseDto<>(fresh,false);
}

private DashboardSummaryDto buildFromDatabase() {
	List<PriorityCount> ticketCountByPriority = dashboardSummaryRepository.countAllByPriority();
	List<StatusCount> ticketCountByStatus = dashboardSummaryRepository.countAllByStatus();
	
	return DashboardSummaryDto.from(ticketCountByStatus, ticketCountByPriority);
}

}
