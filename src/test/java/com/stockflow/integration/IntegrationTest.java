package com.stockflow.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;

/** Starts the whole application once, on a real PostgreSQL in Docker shared by every integration test. */
@SpringBootTest
@AutoConfigureMockMvc
abstract class IntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        POSTGRES.start(); // stopped automatically at the end of the tests
    }

    @Autowired
    protected MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;

    /** Each test starts with an empty database. */
    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("TRUNCATE order_lines, orders, stock_alerts, stock_movements, products, suppliers");
    }

    protected ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected int createSupplier(String email) throws Exception {
        return idOf(send(post("/api/suppliers"), """
                {"name": "Atlas", "email": "%s", "phone": "+212 600000000"}""".formatted(email)));
    }

    /** A product at 10.00 with a critical threshold of 5 and the given stock. */
    protected int createProduct(String sku, int stock) throws Exception {
        int supplierId = createSupplier(sku.toLowerCase() + "@atlas.ma");
        int productId = idOf(send(post("/api/products"), productJson(sku, supplierId)));
        if (stock > 0) {
            move(productId, "ENTREE", stock).andExpect(status().isCreated());
        }
        return productId;
    }

    protected static String productJson(String sku, int supplierId) {
        return """
                {"sku": "%s", "name": "Keyboard %s", "category": "IT", "unitPrice": 10.00,
                 "criticalThreshold": 5, "supplierId": %d}""".formatted(sku, sku, supplierId);
    }

    protected ResultActions move(int productId, String type, int quantity) throws Exception {
        return send(post("/api/stock/movements"), """
                {"productId": %d, "type": "%s", "quantity": %d, "reason": "test"}"""
                .formatted(productId, type, quantity));
    }

    protected void expectStock(int productId, int expected) throws Exception {
        mvc.perform(get("/api/products/{id}", productId))
                .andExpect(jsonPath("$.stockQuantity").value(expected));
    }

    protected static int idOf(ResultActions created) throws Exception {
        String body = created.andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    /** Sends the same request several times at once and returns every HTTP status. */
    protected static List<Integer> inParallel(int times, Callable<ResultActions> request) throws Exception {
        List<Callable<Integer>> calls = new ArrayList<>();
        for (int i = 0; i < times; i++) {
            calls.add(() -> request.call().andReturn().getResponse().getStatus());
        }
        try (ExecutorService pool = Executors.newFixedThreadPool(times)) {
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> result : pool.invokeAll(calls)) {
                statuses.add(result.get());
            }
            return statuses;
        }
    }
}
