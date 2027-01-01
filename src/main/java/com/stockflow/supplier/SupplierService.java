package com.stockflow.supplier;

import com.stockflow.common.ConflictException;
import com.stockflow.common.NotFoundException;
import com.stockflow.product.ProductRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SupplierService {

    private final SupplierRepository suppliers;
    private final ProductRepository products;

    public SupplierService(SupplierRepository suppliers, ProductRepository products) {
        this.suppliers = suppliers;
        this.products = products;
    }

    public SupplierResponse create(SupplierRequest request) {
        String email = normalize(request.email());
        checkEmailIsFree(email, null);
        Supplier supplier = new Supplier(request.name(), email, request.phone());
        return SupplierResponse.from(suppliers.save(supplier));
    }

    @Transactional(readOnly = true)
    public List<SupplierResponse> search(String name) {
        return suppliers.findByNameContainingIgnoreCaseOrderById(name == null ? "" : name).stream()
                .map(SupplierResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public SupplierResponse get(Long id) {
        return SupplierResponse.from(find(id));
    }

    public SupplierResponse update(Long id, SupplierRequest request) {
        Supplier supplier = find(id);
        String email = normalize(request.email());
        checkEmailIsFree(email, id);
        supplier.update(request.name(), email, request.phone());
        return SupplierResponse.from(supplier);
    }

    public void delete(Long id) {
        Supplier supplier = find(id);
        if (products.existsBySupplierId(id)) {
            throw new ConflictException("Supplier " + id + " still has products");
        }
        suppliers.delete(supplier);
    }

    private Supplier find(Long id) {
        return suppliers.findById(id).orElseThrow(() -> new NotFoundException("Supplier", id));
    }

    private void checkEmailIsFree(String email, Long currentId) {
        suppliers.findByEmail(email)
                .filter(other -> !other.getId().equals(currentId))
                .ifPresent(other -> {
                    throw new ConflictException("Email " + email + " is already used");
                });
    }

    private String normalize(String email) {
        return email.toLowerCase(Locale.ROOT);
    }
}
