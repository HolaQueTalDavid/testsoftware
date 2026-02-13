package com.hft.ordergateway.service;

import com.hft.ordergateway.dto.OrderRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * Router Service - Category-Based Order Routing
 * 
 * Routes incoming orders to the appropriate matching engine shard
 * based on the asset category. Currently simulates routing decisions
 * with log output until the downstream matching engines are connected.
 * 
 * Routing Table (Simulated):
 * ┌───────────────┬──────────────────────────┬──────────────┐
 * │ Category      │ Engine Shard             │ Simulated IP │
 * ├───────────────┼──────────────────────────┼──────────────┤
 * │ VEHICLES      │ VEHICLE_ENGINE_SHARD     │ 10.0.0.5     │
 * │ STOCKS        │ STOCK_ENGINE_SHARD       │ 10.0.0.6     │
 * │ REAL_ESTATE   │ REAL_ESTATE_SHARD        │ 10.0.0.7     │
 * └───────────────┴──────────────────────────┴──────────────┘
 */
@Service
public class RouterService {

    private static final Logger log = LoggerFactory.getLogger(RouterService.class);

    /**
     * Routes an order to the appropriate matching engine shard based on category.
     * 
     * This method is fully non-blocking and returns a Mono<Void> to maintain
     * the reactive pipeline. The routing decision is currently simulated with
     * log output.
     * 
     * @param order The incoming order request to route
     * @return Mono<Void> completing after the routing decision is logged
     */
    public Mono<Void> routeOrder(OrderRequest order) {
        return Mono.fromRunnable(() -> {
            switch (order.category().toUpperCase()) {
                case "VEHICLES" -> log.info(
                        "[ROUTER] Dispatching Order {} for {} to VEHICLE_ENGINE_SHARD (Simulated IP: 10.0.0.5)",
                        order.clientOrderId(), order.symbol()
                );

                case "STOCKS" -> log.info(
                        "[ROUTER] Dispatching Order {} for {} to STOCK_ENGINE_SHARD (Simulated IP: 10.0.0.6)",
                        order.clientOrderId(), order.symbol()
                );

                case "REAL_ESTATE" -> log.info(
                        "[ROUTER] Dispatching Order {} for {} to REAL_ESTATE_SHARD (Simulated IP: 10.0.0.7)",
                        order.clientOrderId(), order.symbol()
                );

                default -> log.error(
                        "[ROUTER] ❌ Unknown Category '{}' for Order {} - Cannot route!",
                        order.category(), order.clientOrderId()
                );
            }
        });
    }
}
