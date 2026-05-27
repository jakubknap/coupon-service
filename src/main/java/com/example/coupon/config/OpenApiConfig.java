package com.example.coupon.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI().info(new Info().title("Coupon Service API")
                                            .version("1.0.0")
                                            .description("REST service for managing discount coupons with country-based restrictions and usage limits.")
                                            .contact(new Contact().name("Coupon Service Team")));
    }
}
