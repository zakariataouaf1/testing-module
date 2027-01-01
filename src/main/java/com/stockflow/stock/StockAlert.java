package com.stockflow.stock;

import com.stockflow.product.Product;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/** Raised when a product falls below its critical threshold, resolved when it is restocked. */
@Entity
@Table(name = "stock_alerts")
public class StockAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    private int stockQuantity;
    private int threshold;
    private Instant createdAt;
    private Instant resolvedAt;

    protected StockAlert() {
        // required by JPA
    }

    public StockAlert(Product product) {
        this.product = product;
        this.stockQuantity = product.getStockQuantity();
        this.threshold = product.getCriticalThreshold();
        this.createdAt = Instant.now();
    }

    public void resolve() {
        this.resolvedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Product getProduct() {
        return product;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public int getThreshold() {
        return threshold;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }
}
