package com.example.coupon.properties;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Getter
@Setter
@Validated
@Configuration
@ConfigurationProperties(prefix = "http.client")
public class HttpClientProperties {

    @NotNull
    private Duration connectTimeout;

    @NotNull
    private Duration readTimeout;
}
