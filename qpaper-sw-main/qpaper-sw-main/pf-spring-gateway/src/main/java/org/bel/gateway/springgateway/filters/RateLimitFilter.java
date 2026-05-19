package org.bel.gateway.springgateway.filters;

import org.bel.gateway.springgateway.exception.RateLimitRequestException;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

@Component
class RateLimitFilter implements GlobalFilter,Ordered {
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (hasReachedRateLimit(exchange)) {
            throw new RateLimitRequestException("Too many requests");
        }

        return chain.filter(exchange);
    }

    private boolean hasReachedRateLimit(ServerWebExchange exchange) {
        // Simulates the rate limit being reached
    	if(exchange.getResponse().getHeaders().containsKey("X-RateLimit-Remaining")) {
    		return (Integer.parseInt(exchange.getResponse().getHeaders().getFirst("X-RateLimit-Remaining")) <= 0);
    	}
    	else return false;
    }

	@Override
	public int getOrder() {
		// TODO Auto-generated method stub
		return 6;
	}
}