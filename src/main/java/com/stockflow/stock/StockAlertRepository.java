package com.stockflow.stock;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockAlertRepository extends JpaRepository<StockAlert, Long> {

    Optional<StockAlert> findByProductIdAndResolvedAtIsNull(Long productId);

    List<StockAlert> findByResolvedAtIsNullOrderByIdDesc();

    List<StockAlert> findAllByOrderByIdDesc();
}
