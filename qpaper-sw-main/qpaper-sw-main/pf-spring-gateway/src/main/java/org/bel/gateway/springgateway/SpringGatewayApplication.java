package org.bel.gateway.springgateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.PropertySource;

@SpringBootApplication
@EnableCaching
public class SpringGatewayApplication {
	public static void main(String[] args) {
		SpringApplication.run(SpringGatewayApplication.class, args);
	}
	
}
