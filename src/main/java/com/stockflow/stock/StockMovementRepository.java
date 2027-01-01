package com.stockflow.stock;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    List<StockMovement> findAllByOrderByIdDesc();

    List<StockMovement> findByProductIdOrderByIdDesc(Long productId);
}
