package org.bel.interceptor.filters;

import java.io.IOException;
import java.util.UUID;

import org.bel.interceptor.http.RequestLoggingFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
@Order(0)
public class TraceFilter implements Filter{
	private static final Logger LOGGER = LoggerFactory.getLogger(RequestLoggingFilter.class);
	@Override
	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
			throws IOException, ServletException {
		// TODO Auto-generated method stub
		HttpServletRequest httpRequest = (HttpServletRequest) request;
		if(httpRequest.getRequestURI().endsWith("/health"))
		{
			return;
		}
		String correlationId = httpRequest.getHeader("Correlation-ID");
		if(correlationId==null || correlationId.isEmpty()) {
			correlationId = UUID.randomUUID().toString();
        }
		MDC.put("CORRELATION_ID", correlationId);
		logRequestURI(httpRequest);
		chain.doFilter(httpRequest, response);
		logResponse(response);
	}

	
	 private void logResponse(ServletResponse servletResponse) {
		    HttpServletResponse httpServletResponse = (HttpServletResponse)servletResponse;
		    LOGGER.info("Response code sent: {}", Integer.valueOf(httpServletResponse.getStatus()));
		  }
		  
		  private void logRequestURI(HttpServletRequest httpRequest) {
		    String url = httpRequest.getRequestURL().toString();
		    LOGGER.info("Received request URI    : {} ", url);
		  }
		  @Override
		    public void destroy() {
		        MDC.clear();
		    }

}
