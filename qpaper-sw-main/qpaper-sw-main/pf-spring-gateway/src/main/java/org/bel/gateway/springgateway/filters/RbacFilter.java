package org.bel.gateway.springgateway.filters;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import lombok.extern.slf4j.Slf4j;
import org.bel.gateway.springgateway.RoleAccessLoader;
import org.bel.gateway.springgateway.exception.CustomException;
import org.bel.gateway.springgateway.exception.UnAuthorizedException;
import org.bel.gateway.springgateway.model.UserInfo;
import org.bel.gateway.springgateway.validator.RouteValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

@Slf4j
@Component
public class RbacFilter implements GlobalFilter, Ordered {

	@Autowired
	private RouteValidator validator;

	@Override
	public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
		if (validator.shouldApplyFilters(exchange.getRequest())) {
			String uri = exchange.getRequest().getURI().getPath();
			UserInfo userInfo = exchange.getAttribute("userInfo");
			try {
				Set<String> rolesFromReq = new HashSet<>(userInfo.getSelectedRoleIds());
			Set<String> rolesForReqUri = RoleAccessLoader.getUriRolesMap().get(uri);
			if (rolesForReqUri == null || !rolesForReqUri.stream().anyMatch(rolesFromReq::contains)) {
				throw new UnAuthorizedException("UNAUTHORIZED","Not authorized to access this resource");
			}
			}catch (Exception e) {
				throw new UnAuthorizedException("UNAUTHORIZED","Not authorized to access this resource");
			}
		}
		return chain.filter(exchange);
	}

	@Override
	public int getOrder() {
		return 7;
	}

}
