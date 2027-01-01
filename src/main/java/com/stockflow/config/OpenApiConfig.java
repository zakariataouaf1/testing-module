package com.stockflow.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI stockFlowApi() {
        return new OpenAPI().info(new Info()
                .title("StockFlow API")
                .description("Stock and order management")
                .version("1.0.0"));
    }
}
