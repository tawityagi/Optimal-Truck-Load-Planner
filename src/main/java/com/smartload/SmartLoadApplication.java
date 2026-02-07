package com.smartload;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main application entry point for the SmartLoad Optimization API.
 * 
 * <p>This microservice provides optimal truck load planning by solving
 * a constrained knapsack problem using Dynamic Programming.
 * 
 * <p>The service is stateless and designed to run in a containerized environment.
 * It listens on port 8080 and provides a REST API for load optimization.
 * 
 * @author SmartLoad Team
 */
@SpringBootApplication
public class SmartLoadApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartLoadApplication.class, args);
    }
}
