package it.dlpm.springerrordemo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/**
 * Request payload for creating a demo order.
 */
public record CreateOrderRequest(
        @NotBlank(message = "orderId must not be blank") String orderId,
        @Positive(message = "quantity must be greater than zero") int quantity
) {
}
