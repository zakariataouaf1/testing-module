package com.stockflow.product;

import com.stockflow.common.ConflictException;
import com.stockflow.supplier.Supplier;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import org.hibernate.annotations.DynamicUpdate;

/** DynamicUpdate: editing a product never overwrites a stock quantity changed at the same moment. */
@Entity
@DynamicUpdate
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String sku;
    private String name;
    private String category;
    private BigDecimal unitPrice;
    private int stockQuantity;
    private int criticalThreshold;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    protected Product() {
        // required by JPA
    }

    /** A new product starts with an empty stock: quantities only change through stock movements. */
    public Product(ProductRequest request, Supplier supplier) {
        update(request, supplier);
    }

    public final void update(ProductRequest request, Supplier newSupplier) {
        this.sku = request.sku();
        this.name = request.name();
        this.category = request.category();
        this.unitPrice = request.unitPrice();
        this.criticalThreshold = request.criticalThreshold();
        this.supplier = newSupplier;
    }

    public void addStock(int quantity) {
        this.stockQuantity = Math.addExact(stockQuantity, quantity);
    }

    public void removeStock(int quantity) {
        if (quantity > stockQuantity) {
            throw new ConflictException("Not enough stock for " + sku
                    + ": requested " + quantity + ", available " + stockQuantity);
        }
        this.stockQuantity -= quantity;
    }

    public boolean isBelowThreshold() {
        return stockQuantity < criticalThreshold;
    }

    public Long getId() {
        return id;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public int getCriticalThreshold() {
        return criticalThreshold;
    }

    public Supplier getSupplier() {
        return supplier;
    }
}
