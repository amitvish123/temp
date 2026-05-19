package org.bel.mdms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = "org.bel.mdms")
public class MdmsServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(MdmsServiceApplication.class, args);
	}

}
