package org.bel.reports;

import org.bel.interceptor.InterceptorConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import({ InterceptorConfiguration.class })
public class PfReportsServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(PfReportsServiceApplication.class, args);
	}

}
