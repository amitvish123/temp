package org.bel.interceptor.http;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;


import java.io.IOException;

@Component
public class RequestLoggingFilter implements ClientHttpRequestInterceptor  {

	  private static final Logger LOGGER = LoggerFactory.getLogger(RequestLoggingFilter.class);

	  @Override
	  public ClientHttpResponse intercept(
	      HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {
		request.getHeaders().add("Correlation-ID", MDC.get("CORRELATION_ID"));
	    logRequest(request, body);
	    ClientHttpResponse response = execution.execute(request, body);
	    logResponse(response);
	    return response;
	  }
	 
	  private void logRequest(HttpRequest request, byte[] body) {
	    LOGGER.info("Sending request: {} {}", request.getMethod(), request.getURI());
	  }

	  private void logResponse(ClientHttpResponse response) throws IOException {
	    LOGGER.info("Received response: {}", response.getStatusCode());
	  }
}
