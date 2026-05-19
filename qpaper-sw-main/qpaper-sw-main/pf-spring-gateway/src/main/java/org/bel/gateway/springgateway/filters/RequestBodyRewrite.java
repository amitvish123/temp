package org.bel.gateway.springgateway.filters;
import java.util.HashMap;
import java.util.Map;

import org.bel.gateway.springgateway.exception.CustomException;
import org.bel.gateway.springgateway.exception.InvalidTokenException;
import org.bel.gateway.springgateway.model.UserInfo;
import org.bel.gateway.springgateway.util.RequestBodyInspector;
import org.reactivestreams.Publisher;
import org.springframework.cloud.gateway.filter.factory.rewrite.RewriteFunction;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ServerWebExchange;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;

import reactor.core.publisher.Mono;
@Service
public class RequestBodyRewrite implements RewriteFunction<String, String> {
  @Override
  public Publisher<String> apply(ServerWebExchange exchange, String body) {
    Gson gson = new Gson();
    try {
    	
    	 ObjectMapper objectMapper = new ObjectMapper();
         HashMap<String, Object> map = objectMapper.readValue(body,
		         new TypeReference<HashMap<String, Object>>() { });
      RequestBodyInspector requestBodyInspector = new RequestBodyInspector(map);
      UserInfo userInfo = exchange.getAttribute("userInfo");
      HashMap<String, Object> requestInfo = requestBodyInspector.getRequestInfo();
      if (requestInfo == null) {
          throw new InvalidTokenException("INVALID_REQUEST", "requestInfo with authToken is required in the request body.");
      }
      requestInfo.put("userInfo", userInfo);
      return Mono.just(gson.toJson(map, Map.class));
    } catch (CustomException ex) {
        throw ex;
    } catch (Exception ex) {
    	ex.printStackTrace();
      throw new RuntimeException(
          "An error occured while transforming the request body in class RequestBodyRewrite.");
    }
  }
}