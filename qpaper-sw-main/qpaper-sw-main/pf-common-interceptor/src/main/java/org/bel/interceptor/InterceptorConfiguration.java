package org.bel.interceptor;


import java.util.ArrayList;
import java.util.List;

import org.bel.interceptor.Exception.advice.RestExceptionHandler;
import org.bel.interceptor.config.ObjectMapperFactory;
import org.bel.interceptor.filters.TraceFilter;
import org.bel.interceptor.http.RequestLoggingFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import jakarta.servlet.Filter;

@Configuration
@EnableAspectJAutoProxy
@Import({RestExceptionHandler.class})
public class InterceptorConfiguration  {

	@Bean
    public ObjectMapperFactory objectMapperFactory(Environment environment) {
        return new ObjectMapperFactory(environment);
    }


	 @Bean
	 public FilterRegistrationBean< TraceFilter > filterRegistrationBean() {
	  TraceFilter tracerFilter = new TraceFilter();
	  FilterRegistrationBean <TraceFilter> registrationBean = new FilterRegistrationBean((Filter)tracerFilter, new org.springframework.boot.web.servlet.ServletRegistrationBean[0]);

	  registrationBean.setFilter(tracerFilter);
	  registrationBean.addUrlPatterns("/*");
	  registrationBean.setOrder(1); //set precedence
	  return registrationBean;
	 }
	 
	 @Bean(name = "logAwareRestTemplate")
	    public RestTemplate logAwareRestTemplate() {
	        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
	        RestTemplate restTemplate =
	                new RestTemplate(new BufferingClientHttpRequestFactory(requestFactory));
	        restTemplate.setInterceptors(getInterceptors());
	        return restTemplate;
	    }
	 
	 private List<ClientHttpRequestInterceptor> getInterceptors() {
	        List<ClientHttpRequestInterceptor> interceptors = new ArrayList<>();
	        interceptors.add(new RequestLoggingFilter());
	        return interceptors;
	    }


	
}