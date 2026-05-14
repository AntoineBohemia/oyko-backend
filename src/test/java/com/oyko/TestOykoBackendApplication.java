package com.oyko;

import org.springframework.boot.SpringApplication;

public class TestOykoBackendApplication {

	public static void main(String[] args) {
		SpringApplication.from(OykoBackendApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
