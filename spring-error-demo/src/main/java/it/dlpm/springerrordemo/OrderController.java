package it.dlpm.springerrordemo;

import it.dlpm.springresterrorhandler.exception.ConflictException;
import it.dlpm.springresterrorhandler.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Demo controller exposing endpoints that trigger RFC 9457 Problem Details and error metrics.
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final Map<String, OrderResponse> orders = new ConcurrentHashMap<>();

    public OrderController() {
        orders.put("ORD-100", new OrderResponse("ORD-100", 2, "CONFIRMED"));
    }

    @GetMapping("/boom")
    public OrderResponse triggerUnexpectedError() {
        throw new IllegalStateException("Simulated downstream failure");
    }

    @GetMapping("/{id}")
    public OrderResponse getOrder(@PathVariable String id) {
        OrderResponse order = orders.get(id);
        if (order == null) {
            throw new ResourceNotFoundException("Order '" + id + "' was not found");
        }
        return order;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse createOrder(@Valid @RequestBody CreateOrderRequest request) {
        OrderResponse created = new OrderResponse(request.orderId(), request.quantity(), "CREATED");
        if (orders.putIfAbsent(request.orderId(), created) != null) {
            throw new ConflictException("Order '" + request.orderId() + "' already exists");
        }
        return created;
    }
}
