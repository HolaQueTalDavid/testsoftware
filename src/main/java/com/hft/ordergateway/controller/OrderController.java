package com.hft.ordergateway.controller;

import com.hft.ordergateway.dto.OrderRequest;
import com.hft.ordergateway.service.RouterService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Order Controller - Reactive REST Endpoint for Order Ingestion
 * 
 * Provides a non-blocking POST endpoint for receiving trading orders.
 * Validates the incoming payload and delegates to the RouterService
 * for category-based routing to matching engine shards.
 * 
 * Endpoint: POST /api/v1/orders
 * 
 * This controller is designed for high-throughput scenarios (1,300+ orders/sec)
 * using Spring WebFlux's reactive stack (Netty under the hood).
 */
@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    private final RouterService routerService;

    public OrderController(RouterService routerService) {
        this.routerService = routerService;
    }

    /**
     * Receives an order request, validates it, and routes it to the
     * appropriate matching engine shard.
     * 
     * Flow:
     * 1. Receive JSON body non-blocking (Mono<OrderRequest>)
     * 2. Jakarta Validation ensures required fields are present (@Valid)
     * 3. Delegate to RouterService for category-based routing
     * 4. Return HTTP 200 OK with acknowledgment payload
     * 
     * @param orderRequest The incoming order (deserialized from JSON)
     * @return Mono<ResponseEntity> with status 200 and order acknowledgment
     */
    @PostMapping
    public Mono<ResponseEntity<Map<String, Object>>> submitOrder(
            @Valid @RequestBody Mono<OrderRequest> orderRequest) {

        return orderRequest
                .flatMap(order -> {
                    log.debug("[GATEWAY] Received Order: id={}, category={}, symbol={}, side={}, price={}, qty={}",
                            order.clientOrderId(), order.category(), order.symbol(),
                            order.side(), order.price(), order.quantity());

                    return routerService.routeOrder(order)
                            .thenReturn(ResponseEntity.ok(Map.of(
                                    "status", "ACCEPTED",
                                    "clientOrderId", order.clientOrderId(),
                                    "message", "Order routed to " + order.category() + " engine shard"
                            )));
                });
    }
}
