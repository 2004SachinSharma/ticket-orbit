package com.ticketorbit.dashboard.dto;

public record CachedResponseDto<T>(T data, boolean hit){}