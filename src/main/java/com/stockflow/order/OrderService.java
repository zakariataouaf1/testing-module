package com.stockflow.order;

import com.stockflow.common.ConflictException;
import com.stockflow.common.NotFoundException;
import com.stockflow.product.Product;
import com.stockflow.product.ProductRepository;
import com.stockflow.stock.MovementRequest;
import com.stockflow.stock.MovementType;
import com.stockflow.stock.StockService;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrderService {

    private final OrderRepository orders;
    private final ProductRepository products;
    private final StockService stock;

    public OrderService(OrderRepository orders, ProductRepository products, StockService stock) {
        this.orders = orders;
        this.products = products;
        this.stock = stock;
    }

    public OrderResponse create(OrderRequest request) {
        Order order = new Order(request.customerName());
        addLines(order, request.lines());
        return OrderResponse.from(orders.save(order));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> search(OrderFilter filter) {
        return orders.findAll(filter.toSpecification(), Sort.by("id")).stream()
                .map(OrderResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long id) {
        return OrderResponse.from(find(id));
    }

    /** Only a draft can still be edited. */
    public OrderResponse update(Long id, OrderRequest request) {
        Order order = find(id);
        order.requireStatus(OrderStatus.BROUILLON);
        order.rename(request.customerName());
        order.clearLines();
        orders.flush(); // delete the old lines before inserting the new ones
        addLines(order, request.lines());
        return OrderResponse.from(orders.saveAndFlush(order));
    }

    /** Only a draft can be deleted. */
    public void delete(Long id) {
        Order order = find(id);
        order.requireStatus(OrderStatus.BROUILLON);
        orders.delete(order);
    }

    /** BROUILLON to VALIDEE: every product must be available. The stock does not change yet. */
    public OrderResponse validate(Long id) {
        Order order = find(id);
        order.markValidated();
        for (OrderLine line : order.getLines()) {
            Product product = line.getProduct();
            if (line.getQuantity() > product.getStockQuantity()) {
                throw new ConflictException("Not enough stock for " + product.getSku()
                        + ": requested " + line.getQuantity() + ", available " + product.getStockQuantity());
            }
        }
        return OrderResponse.from(order);
    }

    /** VALIDEE to EXPEDIEE: takes the products out of stock. If one is missing, nothing is shipped. */
    public OrderResponse ship(Long id) {
        Order order = find(id);
        order.markShipped();
        order.getLines().stream()
                // always lock products in the same order, so two shipments cannot block each other
                .sorted(Comparator.comparing(line -> line.getProduct().getId()))
                .forEach(line -> stock.record(new MovementRequest(line.getProduct().getId(),
                        MovementType.SORTIE, line.getQuantity(), "Order " + id)));
        return OrderResponse.from(order);
    }

    private Order find(Long id) {
        return orders.findById(id).orElseThrow(() -> new NotFoundException("Order", id));
    }

    private void addLines(Order order, List<OrderRequest.Line> lines) {
        Set<Long> seen = new HashSet<>();
        for (OrderRequest.Line line : lines) {
            if (!seen.add(line.productId())) {
                throw new ConflictException("Product " + line.productId() + " appears twice in the order");
            }
            Product product = products.findById(line.productId())
                    .orElseThrow(() -> new NotFoundException("Product", line.productId()));
            order.addLine(product, line.quantity());
        }
    }
}
