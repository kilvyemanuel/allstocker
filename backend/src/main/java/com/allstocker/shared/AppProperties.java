package com.allstocker.shared;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.security.oauth2.jwt.Jwt;

import java.math.BigDecimal;
import java.time.Duration;

@ConfigurationProperties("app")
public record AppProperties(Jwt jwt, Venda venda) {
    public record Jwt(Duration acessTtl, Duration refreshTtl) {}
    public record Venda(BigDecimal descontoMaximoVendedor) {}

    public Duration accessTtl() { return jwt.acessTtl(); }
    public Duration refreshTtl() { return jwt.refreshTtl(); }
    public BigDecimal descontoMaximoVendedor() { return venda.descontoMaximoVendedor(); }
}
