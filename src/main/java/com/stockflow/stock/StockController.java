package com.stockflow.stock;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Stock")
@RestController
@RequestMapping("/api/stock")
public class StockController {

    private final StockService service;

    public StockController(StockService service) {
        this.service = service;
    }

    @PostMapping("/movements")
    @ResponseStatus(HttpStatus.CREATED)
    public MovementResponse record(@Valid @RequestBody MovementRequest request) {
        return service.record(request);
    }

    @GetMapping("/movements")
    public List<MovementResponse> movements(@RequestParam(required = false) Long productId) {
        return service.findMovements(productId);
    }

    @GetMapping("/alerts")
    public List<AlertResponse> alerts(@RequestParam(defaultValue = "false") boolean includeResolved) {
        return service.findAlerts(includeResolved);
    }
}
