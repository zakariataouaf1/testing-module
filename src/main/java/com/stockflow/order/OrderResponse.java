package com.stockflow.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id, String customerName, OrderStatus status, Instant createdAt, BigDecimal total, List<Line> lines) {

    public record Line(Long productId, int quantity, BigDecimal unitPrice) {
    }

    public static OrderResponse from(Order order) {
        List<Line> lines = order.getLines().stream()
                .map(line -> new Line(line.getProduct().getId(), line.getQuantity(), line.getUnitPrice()))
                .toList();
        return new OrderResponse(order.getId(), order.getCustomerName(), order.getStatus(), order.getCreatedAt(),
                order.total(), lines);
    }
}
