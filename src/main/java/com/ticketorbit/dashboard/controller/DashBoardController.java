package com.ticketorbit.dashboard.controller;

import com.ticketorbit.dashboard.dto.CachedResponseDto;
import com.ticketorbit.dashboard.dto.DashboardSummaryDto;
import com.ticketorbit.dashboard.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class DashBoardController {
private final DashboardService dashboardService;

@GetMapping("/api/v1/admin/dashboard/summary")
public ResponseEntity<DashboardSummaryDto> getDashboardSummaryWithCacheInfo() {
	CachedResponseDto<DashboardSummaryDto> dashboardSummaryWithCacheInfo = dashboardService.getDashboardSummaryWithCacheInfo();
	return ResponseEntity.status(HttpStatus.OK)
			       
			       .header("X-Cache",
					       dashboardSummaryWithCacheInfo.hit() ? "HIT" : "MISS")
			       
			       .body(dashboardSummaryWithCacheInfo.data());
}

}
