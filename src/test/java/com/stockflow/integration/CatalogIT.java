package com.stockflow.integration;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

/** Suppliers and products. */
class CatalogIT extends IntegrationTest {

    @Test
    void productCanBeCreatedReadUpdatedAndDeleted() throws Exception {
        int supplierId = createSupplier("a@atlas.ma");
        int id = idOf(send(post("/api/products"), productJson("KB-1", supplierId)));

        mvc.perform(get("/api/products/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("KB-1"))
                .andExpect(jsonPath("$.stockQuantity").value(0));

        send(put("/api/products/{id}", id), productJson("KB-2", supplierId)).andExpect(status().isOk());
        mvc.perform(get("/api/products/{id}", id)).andExpect(jsonPath("$.sku").value("KB-2"));

        mvc.perform(delete("/api/products/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/products/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void invalidProductReturns400AndNamesEachField() throws Exception {
        send(post("/api/products"), """
                {"sku": "", "name": "Keyboard", "category": "IT", "unitPrice": -1, "criticalThreshold": 5}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.sku").exists())
                .andExpect(jsonPath("$.fields.unitPrice").exists())
                .andExpect(jsonPath("$.fields.supplierId").exists());
    }

    @Test
    void duplicateSkuReturns409() throws Exception {
        createProduct("KB-1", 0);
        int supplierId = createSupplier("other@atlas.ma");

        send(post("/api/products"), productJson("KB-1", supplierId)).andExpect(status().isConflict());
    }

    @Test
    void filtersCanBeCombined() throws Exception {
        createProduct("LOW", 2);
        createProduct("FULL", 50);

        mvc.perform(get("/api/products").param("category", "it").param("lowStock", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].sku", contains("LOW")));
        mvc.perform(get("/api/products").param("name", "keyboard f"))
                .andExpect(jsonPath("$[*].sku", contains("FULL")));
        mvc.perform(get("/api/products").param("category", "unknown"))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void supplierEmailIsUniqueWhateverTheCase() throws Exception {
        createSupplier("contact@atlas.ma");

        send(post("/api/suppliers"), """
                {"name": "Copy", "email": "CONTACT@atlas.ma"}""")
                .andExpect(status().isConflict());
    }

    @Test
    void supplierWithProductsCannotBeDeleted() throws Exception {
        int supplierId = createSupplier("a@atlas.ma");
        idOf(send(post("/api/products"), productJson("KB-1", supplierId)));

        mvc.perform(delete("/api/suppliers/{id}", supplierId)).andExpect(status().isConflict());
        mvc.perform(get("/api/suppliers/{id}", supplierId)).andExpect(status().isOk());
    }

    /** Here the rule is enforced by the foreign key of PostgreSQL, not by the Java code. */
    @Test
    void productWithMovementsCannotBeDeleted() throws Exception {
        int id = createProduct("KB-1", 10);

        mvc.perform(delete("/api/products/{id}", id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("The operation conflicts with existing data"));
    }
}
