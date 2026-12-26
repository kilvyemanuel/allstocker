package com.allstocker.auth.application.controllers;

import com.allstocker.auth.application.dtos.LoginRequest;
import com.allstocker.auth.application.dtos.TokenResponse;
import com.allstocker.auth.application.dtos.Tokens;
import com.allstocker.auth.application.services.AuthService;
import com.allstocker.shared.config.AppProperties;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    private final AppProperties appProperties;

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest req) {
        return responder(authService.login(req));
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(
            @CookieValue(name = "refreshToken", required = false) String token) {
        return responder(authService.renovar(token));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = "refreshToken", required = false) String token) {
        authService.sair(token);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO))
                .build();
    }

    private ResponseEntity<TokenResponse> responder(Tokens tokens) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        cookie(tokens.refreshToken(), appProperties.refreshTtl()))
                .body(new TokenResponse(tokens.accessToken()));
    }

    private String cookie(String valor, Duration duracao) {
        return ResponseCookie.from("refreshToken", valor)
                .httpOnly(true).secure(true).sameSite("Strict")
                .path("/auth").maxAge(duracao)
                .build().toString();
    }
}
