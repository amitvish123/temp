package org.bel.gateway.springgateway.filters;

import org.bel.gateway.springgateway.exception.CustomException;
import org.bel.gateway.springgateway.exception.InvalidTokenException;
import org.bel.gateway.springgateway.model.UserInfo;
import org.bel.gateway.springgateway.validator.RouteValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ServerWebExchange;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import reactor.core.publisher.Mono;

@Component
public class AuthenticationFilter implements GlobalFilter , Ordered {

    @Autowired
    private RouteValidator validator;
    
    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private RestTemplate template;

    @Value("${redis.token.prefix}")
    private String tokenPrefix;

	@Override
	public int getOrder() {
		// TODO Auto-generated method stub
		return 5;
	}

	@Override
	public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain){
		// TODO Auto-generated method stub
		if ((validator.shouldOnlyAuthenticate(exchange.getRequest()) || validator.shouldApplyFilters(exchange.getRequest()))) {
			
            //header contains token or not
            if (!exchange.getRequest().getHeaders().containsKey(HttpHeaders.AUTHORIZATION)) {
                throw new CustomException("AUTH_TOKEN_REQUIRED","Auth Token required");
            }

            String authToken = exchange.getRequest().getHeaders().get(HttpHeaders.AUTHORIZATION).get(0);
            if (authToken != null && authToken.startsWith("Bearer ")) {
            	authToken = authToken.substring(7);
            }
            String tokenKey = tokenPrefix + authToken.trim();
            if(!redisTemplate.hasKey(tokenKey)) {
            	throw new InvalidTokenException("TOKEN_INVALID_OR_EXPIRED","Token invalid or expired");
            }
            ValueOperations<String, String> valueOps = redisTemplate.opsForValue();
            ObjectMapper mapper = new ObjectMapper();
            mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

            String userInfoStr = (String)valueOps.get(tokenKey);

            UserInfo userInfo = null;
				try {
					userInfo = mapper.readValue(userInfoStr, UserInfo.class);
				} catch (JsonMappingException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (JsonProcessingException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}

            exchange.getAttributes().put("userInfo", userInfo);
          /*  try {
			template.getForObject("http://localhost:8080/auth/validate?token=" + authToken, String.class);
            // jwtUtil.validateToken(authHeader);
            }
            catch (Exception e) {
				throw new RuntimeException("Invalidd Token");
			}*/
		}
		return chain.filter(exchange);
	
	}
	}
