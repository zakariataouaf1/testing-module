package com.stockflow.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/** Order lifecycle: BROUILLON, VALIDEE, EXPEDIEE. */
class OrderIT extends IntegrationTest {

    @Test
    void orderGoesFromDraftToShippedAndReducesTheStock() throws Exception {
        int product = createProduct("KB-1", 10);
        int order = createOrder("Sara", product, 7);
        expectOrder(order, "BROUILLON");

        validate(order).andExpect(status().isOk());
        expectOrder(order, "VALIDEE");
        expectStock(product, 10);

        ship(order).andExpect(status().isOk());
        expectOrder(order, "EXPEDIEE");
        expectStock(product, 3);
        mvc.perform(get("/api/stock/alerts")).andExpect(jsonPath("$[*].productId", contains(product)));
        mvc.perform(get("/api/stock/movements"))
                .andExpect(jsonPath("$[0].reason").value("Order " + order));
    }

    @Test
    void stepsCannotBeSkippedNorRepeated() throws Exception {
        int order = createOrder("Sara", createProduct("KB-1", 10), 1);

        ship(order).andExpect(status().isConflict());
        validate(order).andExpect(status().isOk());
        validate(order).andExpect(status().isConflict());
        mvc.perform(delete("/api/orders/{id}", order)).andExpect(status().isConflict());
    }

    @Test
    void validationWithoutEnoughStockKeepsTheDraft() throws Exception {
        int order = createOrder("Sara", createProduct("KB-1", 2), 3);

        validate(order).andExpect(status().isConflict());

        expectOrder(order, "BROUILLON");
    }

    /** The first product is available, the second is not any more: the whole shipment is cancelled. */
    @Test
    void shipmentIsAllOrNothing() throws Exception {
        int first = createProduct("KB-1", 10);
        int second = createProduct("KB-2", 5);
        int order = idOf(send(post("/api/orders"), """
                {"customerName": "Sara", "lines": [
                    {"productId": %d, "quantity": 2}, {"productId": %d, "quantity": 5}]}"""
                .formatted(first, second)));
        validate(order).andExpect(status().isOk());
        move(second, "SORTIE", 1).andExpect(status().isCreated());

        ship(order).andExpect(status().isConflict());

        expectOrder(order, "VALIDEE");
        expectStock(first, 10);
        expectStock(second, 4);
    }

    @Test
    void draftCanBeEditedWithTheSameProduct() throws Exception {
        int product = createProduct("KB-1", 10);
        int order = createOrder("Sara", product, 1);

        send(put("/api/orders/{id}", order), orderJson("Omar", product, 4))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(40.0));

        mvc.perform(get("/api/orders/{id}", order))
                .andExpect(jsonPath("$.customerName").value("Omar"))
                .andExpect(jsonPath("$.lines[*].quantity", contains(4)));
    }

    @Test
    void ordersCanBeFilteredByStatusCustomerAndDate() throws Exception {
        int product = createProduct("KB-1", 10);
        validate(createOrder("Sara", product, 1));
        createOrder("Omar", product, 1);
        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        mvc.perform(get("/api/orders").param("status", "VALIDEE"))
                .andExpect(jsonPath("$[*].customerName", contains("Sara")));
        mvc.perform(get("/api/orders").param("customer", "oma"))
                .andExpect(jsonPath("$[*].customerName", contains("Omar")));
        mvc.perform(get("/api/orders")
                        .param("from", today.minusDays(1).toString())
                        .param("to", today.plusDays(1).toString()))
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/orders").param("from", today.plusDays(2).toString()))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void orderWithoutLinesReturns400AndUnknownOrder404() throws Exception {
        send(post("/api/orders"), """
                {"customerName": "Sara", "lines": []}""")
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/orders/{id}", 999_999)).andExpect(status().isNotFound());
    }

    /** Someone clicks 5 times on "ship": the products must leave the stock only once. */
    @Test
    void sameOrderIsNeverShippedTwice() throws Exception {
        int product = createProduct("KB-1", 10);
        int order = createOrder("Sara", product, 2);
        validate(order).andExpect(status().isOk());

        List<Integer> statuses = inParallel(5, () -> ship(order));

        assertThat(Collections.frequency(statuses, 200)).isEqualTo(1);
        assertThat(Collections.frequency(statuses, 409)).isEqualTo(4);
        expectStock(product, 8);
    }

    private int createOrder(String customer, int productId, int quantity) throws Exception {
        return idOf(send(post("/api/orders"), orderJson(customer, productId, quantity)));
    }

    private static String orderJson(String customer, int productId, int quantity) {
        return """
                {"customerName": "%s", "lines": [{"productId": %d, "quantity": %d}]}"""
                .formatted(customer, productId, quantity);
    }

    private ResultActions validate(int orderId) throws Exception {
        return mvc.perform(post("/api/orders/{id}/validate", orderId));
    }

    private ResultActions ship(int orderId) throws Exception {
        return mvc.perform(post("/api/orders/{id}/ship", orderId));
    }

    private void expectOrder(int orderId, String expectedStatus) throws Exception {
        mvc.perform(get("/api/orders/{id}", orderId)).andExpect(jsonPath("$.status").value(expectedStatus));
    }
}
