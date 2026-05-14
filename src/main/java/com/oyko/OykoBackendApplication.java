package com.oyko;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class OykoBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(OykoBackendApplication.class, args);
	}

}
