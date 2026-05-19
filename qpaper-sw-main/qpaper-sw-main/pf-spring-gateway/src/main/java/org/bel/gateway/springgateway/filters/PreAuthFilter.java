package org.bel.gateway.springgateway.filters;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;

import org.bel.gateway.springgateway.util.RequestBodyInspector;
import org.bel.gateway.springgateway.validator.RouteValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class PreAuthFilter implements GlobalFilter, Ordered {

	@Autowired
	private RouteValidator validator;

	@Override
	public int getOrder() {
		// TODO Auto-generated method stub
		return 4;
	}

	@Override
	public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
		ServerHttpRequest request = exchange.getRequest();
		if ((validator.shouldOnlyAuthenticate(request) || validator.shouldApplyFilters(request)) && request.getBody() != null &&
                request.getHeaders().getContentType() != null &&
                request.getHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_JSON)) {
			Flux<DataBuffer> cachedData = request.getBody().cache();
			return DataBufferUtils.join(cachedData).flatMap(body -> {
				String authToken = null;
			//	String  cachedBody = exchange.getAttribute(ServerWebExchangeUtils.CACHED_REQUEST_BODY_ATTR);
				byte[] bytes = new byte[body.readableByteCount()];
				body.read(bytes);
				String requestBodyStr = new String(bytes, StandardCharsets.UTF_8);
				ObjectMapper objectMapper = new ObjectMapper();
				HashMap<String, Object> map = new HashMap<>();
				try {
					map = objectMapper.readValue(requestBodyStr, new TypeReference<HashMap<String, Object>>() {
					});
					RequestBodyInspector requestBodyInspector = new RequestBodyInspector(map);
					HashMap<String, Object> requestInfo = requestBodyInspector.getRequestInfo();
					if (requestInfo != null) {
						authToken = (String) requestInfo.get("authToken");
						if (authToken != null) {
							exchange.getRequest().mutate().header("Authorization", "Bearer " + authToken);
						}
					}
					
				} catch (JsonMappingException e) {
					e.printStackTrace();
				} catch (JsonProcessingException e) {
					e.printStackTrace();
				} 
				return chain.filter(exchange.mutate().request(request).build());
			});

		}
		else
			return chain.filter(exchange);
	}

}
