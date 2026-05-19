package org.bel.userservice;

// import org.bel.interceptor.InterceptorConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;

@SpringBootApplication
// @Import({InterceptorConfiguration.class})
@ComponentScan(basePackages = { "org.bel.census.employee", "org.bel.userservice", "utility" })
public class UserServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(UserServiceApplication.class, args);
	}
}