package com.stockflow.stock;

import java.time.Instant;

public record MovementResponse(
        Long id, Long productId, MovementType type, int quantity, String reason, Instant createdAt) {

    public static MovementResponse from(StockMovement movement) {
        return new MovementResponse(movement.getId(), movement.getProduct().getId(), movement.getType(),
                movement.getQuantity(), movement.getReason(), movement.getCreatedAt());
    }
}
