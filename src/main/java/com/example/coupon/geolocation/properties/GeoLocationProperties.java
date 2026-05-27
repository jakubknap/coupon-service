package com.example.coupon.geolocation.properties;

import com.neovisionaries.i18n.CountryCode;
import jakarta.validation.constraints.NotBlank;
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
@ConfigurationProperties(prefix = "geo-location")
public class GeoLocationProperties {

    @NotBlank
    private String url;

    @NotNull
    private Duration cacheTtl;

    private CountryCode privateIpFallbackCountry;
}
