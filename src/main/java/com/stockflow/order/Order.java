package com.stockflow.order;

import com.stockflow.common.ConflictException;
import com.stockflow.product.Product;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String customerName;

    @Enumerated(EnumType.STRING)
    private OrderStatus status = OrderStatus.BROUILLON;

    private Instant createdAt = Instant.now();

    /** Detects two requests changing the same order at the same time. */
    @Version
    private Long version;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderLine> lines = new ArrayList<>();

    protected Order() {
        // required by JPA
    }

    public Order(String customerName) {
        this.customerName = customerName;
    }

    public void rename(String newCustomerName) {
        this.customerName = newCustomerName;
    }

    public void addLine(Product product, int quantity) {
        lines.add(new OrderLine(this, product, quantity));
    }

    public void clearLines() {
        lines.clear();
    }

    public void markValidated() {
        requireStatus(OrderStatus.BROUILLON);
        this.status = OrderStatus.VALIDEE;
    }

    public void markShipped() {
        requireStatus(OrderStatus.VALIDEE);
        this.status = OrderStatus.EXPEDIEE;
    }

    public void requireStatus(OrderStatus expected) {
        if (status != expected) {
            throw new ConflictException("Order " + id + " is " + status + ", expected " + expected);
        }
    }

    public BigDecimal total() {
        return lines.stream().map(OrderLine::total).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Long getId() {
        return id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<OrderLine> getLines() {
        return List.copyOf(lines);
    }
}
