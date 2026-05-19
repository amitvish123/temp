package org.bel.gateway.springgateway.filters;

import org.bel.gateway.springgateway.model.UserInfo;
import org.bel.gateway.springgateway.validator.RouteValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.factory.rewrite.ModifyRequestBodyGatewayFilterFactory;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.extern.slf4j.Slf4j;
import com.google.gson.Gson;

import reactor.core.publisher.Mono;

@Slf4j
@Component
public class RequestEnrichmentFilter implements GlobalFilter, Ordered {
	@Autowired
	private ModifyRequestBodyGatewayFilterFactory modifyRequestBodyFilter;

	@Autowired
	private RequestBodyRewrite requestBodyRewrite;

	@Autowired
	private RouteValidator validator;

	@Override
	public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

		ServerHttpRequest request = exchange.getRequest();



		if (validator.shouldOnlyAuthenticate(exchange.getRequest()) || validator.shouldApplyFilters(request)) {
			if (isMultipartRequest(request)) {

                UserInfo userInfo = exchange.getAttribute("userInfo");
                ObjectMapper mapper = new ObjectMapper();
                try {
                    String userInfoJson = mapper.writeValueAsString(userInfo);
                    request = exchange.getRequest().mutate()
                            .header("userInfo", userInfoJson)
                            .build();


                } catch (JsonProcessingException e) {
                    throw new RuntimeException("Failed to convert userInfo to JSON", e);
                }
				String uuid = userInfo.getUserDetails().getUuid().toString();
				request = exchange.getRequest().mutate().header("userUuid", uuid).build();

				return chain.filter(exchange.mutate().request(request).build());
			} else if (exchange.getRequest().getMethod() == HttpMethod.POST) {
				return modifyRequestBodyFilter.apply(new ModifyRequestBodyGatewayFilterFactory.Config()
						.setRewriteFunction(String.class, String.class, requestBodyRewrite)).filter(exchange, chain);
			}
		}
		return chain.filter(exchange);
	}

	private boolean isMultipartRequest(ServerHttpRequest request) {
		HttpHeaders headers = request.getHeaders();
		return MediaType.MULTIPART_FORM_DATA.isCompatibleWith(headers.getContentType());
	}

	@Override
	public int getOrder() {
		return 6;
	}
}