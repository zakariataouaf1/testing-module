package com.stockflow.product;

import com.stockflow.common.ConflictException;
import com.stockflow.common.NotFoundException;
import com.stockflow.supplier.Supplier;
import com.stockflow.supplier.SupplierRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProductService {

    private final ProductRepository products;
    private final SupplierRepository suppliers;

    public ProductService(ProductRepository products, SupplierRepository suppliers) {
        this.products = products;
        this.suppliers = suppliers;
    }

    public ProductResponse create(ProductRequest request) {
        checkSkuIsFree(request.sku(), null);
        Product product = new Product(request, findSupplier(request.supplierId()));
        return ProductResponse.from(products.save(product));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> search(ProductFilter filter) {
        return products.findAll(filter.toSpecification(), Sort.by("id")).stream()
                .map(ProductResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse get(Long id) {
        return ProductResponse.from(find(id));
    }

    public ProductResponse update(Long id, ProductRequest request) {
        Product product = find(id);
        checkSkuIsFree(request.sku(), id);
        product.update(request, findSupplier(request.supplierId()));
        return ProductResponse.from(product);
    }

    /** A product used by a movement or an order is protected by the database and returns 409. */
    public void delete(Long id) {
        products.delete(find(id));
    }

    private Product find(Long id) {
        return products.findById(id).orElseThrow(() -> new NotFoundException("Product", id));
    }

    private Supplier findSupplier(Long id) {
        return suppliers.findById(id).orElseThrow(() -> new NotFoundException("Supplier", id));
    }

    private void checkSkuIsFree(String sku, Long currentId) {
        products.findBySku(sku)
                .filter(other -> !other.getId().equals(currentId))
                .ifPresent(other -> {
                    throw new ConflictException("SKU " + sku + " is already used");
                });
    }
}
