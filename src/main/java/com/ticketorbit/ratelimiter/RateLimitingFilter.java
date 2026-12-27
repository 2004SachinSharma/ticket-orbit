package com.ticketorbit.ratelimiter;


import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.redis.lettuce.cas.LettuceBasedProxyManager;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
@Slf4j
@RequiredArgsConstructor
public class RateLimitingFilter extends OncePerRequestFilter {

    private final LettuceBasedProxyManager<byte[]> proxyManager;
    private final ObjectMapper objectMapper; // JSON error body banane ke liye

   @Value("${app.ratelimit.enabled:true}")
   private boolean rateLimitEnabled;

@Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        
        if (!rateLimitEnabled) {
            filterChain.doFilter(request, response);
            return;
        }
    
        String path = request.getRequestURI();
        String scope;
        String identifier;
        Bandwidth bandwidth;

        if (path.equals("/api/v1/auth/login/public")) {
            scope = "login";
            identifier = resolveClientIp(request); // IP-based
            bandwidth = RateLimitRules.loginLimit();
        } else if (path.equals("/api/v1/tickets") && "POST".equalsIgnoreCase(request.getMethod())) {
            scope = "create-ticket";
            identifier = resolveUserId(request); // user-based
            bandwidth = RateLimitRules.createTicketLimit();
        } else if (path.startsWith("/api/v1/")) {
            scope = "general";
            identifier = resolveUserId(request);
            bandwidth = RateLimitRules.generalLimit();
        } else {
            filterChain.doFilter(request, response); // non-API paths untouched
            return;
        }

        String bucketKey = "rl:" + scope + ":" + identifier;

        try {
            BucketConfiguration config = BucketConfiguration.builder().addLimit(bandwidth).build();
            Bucket bucket = proxyManager.builder().build(bucketKey.getBytes(StandardCharsets.UTF_8), () -> config);

            ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

            if (probe.isConsumed()) {
                response.setHeader("X-Rate-Limit-Remaining", String.valueOf(probe.getRemainingTokens()));
                filterChain.doFilter(request, response); // allow
            } else {
                long retryAfterSeconds = probe.getNanosToWaitForRefill() / 1_000_000_000;
                writeRateLimitExceededResponse(response, request, retryAfterSeconds);
            }
        } catch (Exception e) {
            // FAIL-OPEN: Redis down ho to block mat karo, bas warn karo
            log.warn("Rate limiter check failed (Redis unreachable?), allowing request", e);
            filterChain.doFilter(request, response);
        }
    }

    private void writeRateLimitExceededResponse(HttpServletResponse response, HttpServletRequest request,
                                                 long retryAfterSeconds) throws IOException {
        response.setStatus(429);
        response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
        response.setContentType("application/json");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", 429);
        body.put("code", "RATE_LIMITED");
        body.put("message", "Too many requests. Please try again in " + retryAfterSeconds + " seconds.");
        body.put("path", request.getRequestURI());
        body.put("fieldErrors", null);

        response.getWriter().write(objectMapper.writeValueAsString(body));
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For"); // Nginx ke peeche, Flag 4
        return (forwarded != null) ? forwarded.split(",")[0].trim() : request.getRemoteAddr();
    }

    private String resolveUserId(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth != null && auth.isAuthenticated()) ? auth.getName() : resolveClientIp(request);
    }
}