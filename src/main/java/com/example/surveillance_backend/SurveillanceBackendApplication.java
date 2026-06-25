package com.example.surveillance_backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@ConfigurationPropertiesScan
@EntityScan(basePackages = "com.surveillance.contracts.entity")
@EnableJpaRepositories(basePackages = "com.example.surveillance_backend.persistence")
public class SurveillanceBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(SurveillanceBackendApplication.class, args);
	}
}
