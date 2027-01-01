package com.stockflow.stock;

import com.stockflow.common.NotFoundException;
import com.stockflow.product.Product;
import com.stockflow.product.ProductRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The only place where a stock quantity changes. */
@Service
@Transactional
public class StockService {

    private final ProductRepository products;
    private final StockMovementRepository movements;
    private final StockAlertRepository alerts;

    public StockService(ProductRepository products, StockMovementRepository movements, StockAlertRepository alerts) {
        this.products = products;
        this.movements = movements;
        this.alerts = alerts;
    }

    public MovementResponse record(MovementRequest request) {
        Long productId = request.productId();
        Product product = products.findByIdForUpdate(productId)
                .orElseThrow(() -> new NotFoundException("Product", productId));

        if (request.type() == MovementType.ENTREE) {
            product.addStock(request.quantity());
        } else {
            product.removeStock(request.quantity());
        }
        updateAlert(product);

        StockMovement movement =
                new StockMovement(product, request.type(), request.quantity(), request.reason());
        return MovementResponse.from(movements.save(movement));
    }

    @Transactional(readOnly = true)
    public List<MovementResponse> findMovements(Long productId) {
        List<StockMovement> found = productId == null
                ? movements.findAllByOrderByIdDesc()
                : movements.findByProductIdOrderByIdDesc(productId);
        return found.stream().map(MovementResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> findAlerts(boolean includeResolved) {
        List<StockAlert> found = includeResolved
                ? alerts.findAllByOrderByIdDesc()
                : alerts.findByResolvedAtIsNullOrderByIdDesc();
        return found.stream().map(AlertResponse::from).toList();
    }

    /** Opens one alert when the stock is too low, closes it once the product is restocked. */
    private void updateAlert(Product product) {
        Optional<StockAlert> openAlert = alerts.findByProductIdAndResolvedAtIsNull(product.getId());
        if (!product.isBelowThreshold()) {
            openAlert.ifPresent(StockAlert::resolve);
        } else if (openAlert.isEmpty()) {
            alerts.save(new StockAlert(product));
        }
    }
}
