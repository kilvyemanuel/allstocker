package com.allstocker.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.time.Duration;

@ConfigurationProperties("app")
public record AppProperties(Jwt jwt, Venda venda) {
    public record Jwt(Duration accessTtl, Duration refreshTtl) {}
    public record Venda(BigDecimal descontoMaximoVendedor) {}

    public Duration accessTtl() { return jwt.accessTtl(); }
    public Duration refreshTtl() { return jwt.refreshTtl(); }
    public BigDecimal descontoMaximoVendedor() { return venda.descontoMaximoVendedor(); }
}
