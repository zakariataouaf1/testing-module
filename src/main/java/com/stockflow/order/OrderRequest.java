package com.stockflow.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record OrderRequest(
        @NotBlank @Size(max = 100) String customerName,
        @NotEmpty List<@NotNull @Valid Line> lines) {

    public record Line(@NotNull Long productId, @NotNull @Positive Integer quantity) {
    }
}
