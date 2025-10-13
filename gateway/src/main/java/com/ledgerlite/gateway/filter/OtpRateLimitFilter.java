package com.ledgerlite.gateway.filter;

import com.ledgerlite.gateway.util.GatewayProps;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple sliding-window in-memory rate limiter for OTP endpoints.
 * Limits requests per client key (IP) to maxRequests per windowSeconds.
 * NOTE: This is for demo/local use. For production use RedisRateLimiter or token-bucket with central storage.
 */
@Component
public class OtpRateLimitFilter implements GlobalFilter, Ordered {

    private final Logger log = LoggerFactory.getLogger(OtpRateLimitFilter.class);

    // store injected config instead of @Value so GatewayProps is used
    private final int windowSeconds;
    private final int maxRequests;

    // clientKey -> deque of epochSecond timestamps of requests
    private final Map<String, Deque<Long>> store = new ConcurrentHashMap<>();

    // apply only to these paths (adjust if using different prefixes)
    private final Set<String> watchedPaths = Set.of("/auth/otp/send", "/auth/otp/verify");

    public OtpRateLimitFilter(GatewayProps props) {
        this.windowSeconds = props.getWindowSeconds();
        this.maxRequests = props.getMaxRequests();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, org.springframework.cloud.gateway.filter.GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        if (!isWatched(path)) {
            return chain.filter(exchange);
        }

        String clientKey = resolveClientKey(exchange);
        long now = Instant.now().getEpochSecond();

        Deque<Long> deque = store.computeIfAbsent(clientKey, k -> new ArrayDeque<>());
        synchronized (deque) {
            // remove timestamps older than window
            while (!deque.isEmpty() && deque.peekFirst() <= now - windowSeconds) {
                deque.pollFirst();
            }
            if (deque.size() >= maxRequests) {
                log.warn("Rate limit exceeded for {} on path {} (limit {}/{})", clientKey, path, deque.size(), maxRequests);
                exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
                exchange.getResponse().getHeaders().add("Retry-After", String.valueOf(windowSeconds));
                return exchange.getResponse().setComplete();
            } else {
                deque.addLast(now);
            }
        }
        return chain.filter(exchange);
    }

    private boolean isWatched(String path) {
        return watchedPaths.stream().anyMatch(path::equals);
    }

    private String resolveClientKey(ServerWebExchange exchange) {
        List<String> xff = exchange.getRequest().getHeaders().getOrEmpty("X-Forwarded-For");
        if (!xff.isEmpty()) return xff.get(0);
        String ip = exchange.getRequest().getRemoteAddress() != null ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress() : "unknown";
        return ip;
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
