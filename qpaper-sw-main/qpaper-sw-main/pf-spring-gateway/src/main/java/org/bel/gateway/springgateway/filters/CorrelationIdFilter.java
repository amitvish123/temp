package org.bel.gateway.springgateway.filters;
import java.util.UUID;

import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

@Component
@Slf4j
public class CorrelationIdFilter  implements GlobalFilter , Ordered {
	@Override
	public int getOrder() {
		return 3;
	}

	@Override
	public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
		String correlationId = exchange.getRequest().getHeaders().getFirst("Correlation-ID");
        if (correlationId == null) {
            correlationId = UUID.randomUUID().toString();
        }
        
		ServerHttpRequest request = exchange.getRequest();
		request = exchange.getRequest().mutate().header("Correlation-ID",correlationId).build();
		MDC.put("CORRELATION_ID", request.getHeaders().getFirst("Correlation-ID"));
		return chain.filter(exchange.mutate().request(request).build());
	}
	 
	
}
