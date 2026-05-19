package org.bel.gateway.springgateway.filters;

import org.bel.gateway.springgateway.exception.InvalidTokenException;
import org.bel.gateway.springgateway.validator.RouteValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class CandidateSessionFilter implements GlobalFilter, Ordered {

    @Autowired
    private RouteValidator validator;

    @Autowired
    private ReactiveStringRedisTemplate reactiveRedisTemplate;

    @Value("${redis.candidate.session.prefix}")
    private String sessionPrefix;

    @Override
    public int getOrder() {
        return 5;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!validator.isCandidateEndpoint(exchange.getRequest())) {
            return chain.filter(exchange);
        }

        if (!exchange.getRequest().getHeaders().containsKey(HttpHeaders.AUTHORIZATION)) {
            throw new InvalidTokenException("AUTH_TOKEN_REQUIRED", "Auth Token required");
        }

        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        String sessionId = authHeader;
        if (sessionId != null && sessionId.startsWith("Bearer ")) {
            sessionId = sessionId.substring(7);
        }

        if (sessionId == null || sessionId.isBlank()) {
            throw new InvalidTokenException("AUTH_TOKEN_REQUIRED", "Auth Token required");
        }

        String redisKey = sessionPrefix + sessionId.trim();
        final String finalSessionId = sessionId.trim();

        return reactiveRedisTemplate.opsForValue().get(redisKey)
            .switchIfEmpty(Mono.error(
                new InvalidTokenException("TOKEN_INVALID_OR_EXPIRED", "Token invalid or expired")))
            .flatMap(userClaimsJson -> {
                log.info("Candidate session validated for sessionId={}", finalSessionId);

                ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                    .header("X-Candidate-UserClaims", userClaimsJson)
                    .header("X-Candidate-Session-Id", finalSessionId)
                    .build();

                return chain.filter(exchange.mutate().request(mutatedRequest).build());
            });
    }
}
