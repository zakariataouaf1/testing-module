package com.stockflow.product;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/** Search criteria. Every criterion is optional and they can be combined. */
public record ProductFilter(String name, String category, Long supplierId, Boolean lowStock) {

    public Specification<Product> toSpecification() {
        return (product, query, cb) -> {
            List<Predicate> criteria = new ArrayList<>();
            if (name != null) {
                criteria.add(cb.like(cb.lower(product.get("name")), "%" + name.toLowerCase(Locale.ROOT) + "%"));
            }
            if (category != null) {
                criteria.add(cb.equal(cb.lower(product.get("category")), category.toLowerCase(Locale.ROOT)));
            }
            if (supplierId != null) {
                criteria.add(cb.equal(product.get("supplier").get("id"), supplierId));
            }
            if (lowStock != null) {
                Predicate isLow = cb.lt(product.<Integer>get("stockQuantity"),
                        product.<Integer>get("criticalThreshold"));
                criteria.add(lowStock ? isLow : cb.not(isLow));
            }
            return cb.and(criteria.toArray(new Predicate[0]));
        };
    }
}
