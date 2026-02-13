package com.hft.ordergateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Order Gateway Microservice - Entry Point
 * 
 * High-Frequency Trading System
 * Handles order ingestion and routing to category-specific matching engine shards.
 * Built with Spring Boot 3.2 WebFlux for fully non-blocking I/O.
 */
@SpringBootApplication
public class OrderGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderGatewayApplication.class, args);
    }
}
