package it.dlpm.springerrordemo;

/**
 * Response payload representing a demo order.
 */
public record OrderResponse(String orderId, int quantity, String status) {
}
