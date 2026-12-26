package com.allstocker.auth.application.dtos;

public record Tokens(
        String accessToken,
        String refreshToken
) {}
