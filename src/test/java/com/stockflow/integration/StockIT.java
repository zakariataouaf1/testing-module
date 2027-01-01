package com.stockflow.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Stock movements and low-stock alerts. */
class StockIT extends IntegrationTest {

    @Test
    void movementsChangeTheStockAndStayInTheHistory() throws Exception {
        int id = createProduct("KB-1", 20);

        move(id, "SORTIE", 8).andExpect(status().isCreated());

        expectStock(id, 12);
        mvc.perform(get("/api/stock/movements").param("productId", String.valueOf(id)))
                .andExpect(jsonPath("$[*].type", contains("SORTIE", "ENTREE")))
                .andExpect(jsonPath("$[*].quantity", contains(8, 20)));
    }

    @Test
    void refusedExitChangesNothing() throws Exception {
        int id = createProduct("KB-1", 20);

        move(id, "SORTIE", 21).andExpect(status().isConflict());

        expectStock(id, 20);
        mvc.perform(get("/api/stock/movements")).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void invalidMovementReturns400AndUnknownProduct404() throws Exception {
        int id = createProduct("KB-1", 0);

        move(id, "ENTREE", 0).andExpect(status().isBadRequest());
        move(id, "OTHER", 1).andExpect(status().isBadRequest());
        move(id + 1, "ENTREE", 1).andExpect(status().isNotFound());
    }

    @Test
    void alertOpensBelowTheThresholdAndClosesAfterRestocking() throws Exception {
        int id = createProduct("KB-1", 10);

        move(id, "SORTIE", 5);
        mvc.perform(get("/api/stock/alerts")).andExpect(jsonPath("$", hasSize(0)));

        move(id, "SORTIE", 1);
        move(id, "SORTIE", 1);
        mvc.perform(get("/api/stock/alerts"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].productId").value(id))
                .andExpect(jsonPath("$[0].stockQuantity").value(4));

        move(id, "ENTREE", 10);
        mvc.perform(get("/api/stock/alerts")).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/stock/alerts").param("includeResolved", "true"))
                .andExpect(jsonPath("$[0].resolvedAt", notNullValue()));
    }

    /** 20 customers want one item at the same time, but there are only 10 items. */
    @Test
    void parallelExitsNeverSellMoreThanTheStock() throws Exception {
        int id = createProduct("KB-1", 10);

        List<Integer> statuses = inParallel(20, () -> move(id, "SORTIE", 1));

        assertThat(Collections.frequency(statuses, 201)).isEqualTo(10);
        assertThat(Collections.frequency(statuses, 409)).isEqualTo(10);
        expectStock(id, 0);
    }
}
