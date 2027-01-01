package com.stockflow.order;

import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/** Search criteria. Every criterion is optional; both dates are included (UTC). */
public record OrderFilter(OrderStatus status, String customer, LocalDate from, LocalDate to) {

    public Specification<Order> toSpecification() {
        return (order, query, cb) -> {
            List<Predicate> criteria = new ArrayList<>();
            if (status != null) {
                criteria.add(cb.equal(order.get("status"), status));
            }
            if (customer != null) {
                criteria.add(cb.like(cb.lower(order.get("customerName")),
                        "%" + customer.toLowerCase(Locale.ROOT) + "%"));
            }
            if (from != null) {
                criteria.add(cb.greaterThanOrEqualTo(order.get("createdAt"),
                        from.atStartOfDay().toInstant(ZoneOffset.UTC)));
            }
            if (to != null) {
                criteria.add(cb.lessThan(order.get("createdAt"),
                        to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC)));
            }
            return cb.and(criteria.toArray(new Predicate[0]));
        };
    }
}
