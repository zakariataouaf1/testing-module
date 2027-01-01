package com.stockflow.stock;

import java.time.Instant;

public record AlertResponse(
        Long id, Long productId, int stockQuantity, int threshold, Instant createdAt, Instant resolvedAt) {

    public static AlertResponse from(StockAlert alert) {
        return new AlertResponse(alert.getId(), alert.getProduct().getId(), alert.getStockQuantity(),
                alert.getThreshold(), alert.getCreatedAt(), alert.getResolvedAt());
    }
}
