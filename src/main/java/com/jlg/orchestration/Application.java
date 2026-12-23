package com.jlg.orchestration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.retry.annotation.EnableRetry;

/** Entry point for the OLE Machines Spring Boot application. */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableRetry
public class Application {

	private static final Logger logger = LoggerFactory.getLogger(Application.class);

	public static void main(String[] args) {
		logger.info("Starting OLE Orchestration application");
		SpringApplication.run(Application.class, args);
		logger.info("OLE Orchestration application started successfully");
	}
}