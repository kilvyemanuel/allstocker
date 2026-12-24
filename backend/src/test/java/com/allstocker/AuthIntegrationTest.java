package com.allstocker;

import com.allstocker.auth.application.dtos.LoginRequest;
import com.allstocker.auth.application.services.AuthService;
import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.auth.domain.enums.Perfil;
import com.allstocker.auth.infrastructure.repositories.RefreshTokenRepository;
import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class AuthIntegrationTest {

    private static final String EMAIL = "maria@teste.com";
    private static final String SENHA = "senha123";

    @Autowired WebApplicationContext context;
    @Autowired UsuarioRepository usuarioRepository;
    @Autowired RefreshTokenRepository tokenRepository;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired AuthService authService;
    @Autowired JwtDecoder jwtDecoder;
    @Autowired JdbcTemplate jdbc;

    private MockMvc mvc;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        // Só apaga o banco descartável do Testcontainers.
        tokenRepository.deleteAll();
        usuarioRepository.deleteAll();
        usuario = usuarioRepository.save(
                Usuario.criar("Maria", EMAIL, passwordEncoder.encode(SENHA), Perfil.CAIXA));
    }

    // ---------- login ----------

    @Test
    void loginDevolveAccessTokenECookieProtegido() throws Exception {
        var resultado = login(EMAIL, SENHA).andExpect(status().isOk()).andReturn();

        var jwt = jwtDecoder.decode(accessToken(resultado));
        assertThat(jwt.getSubject()).isEqualTo(usuario.getId().toString());
        assertThat(jwt.getClaimAsString("perfil")).isEqualTo("CAIXA");
        assertThat(resultado.getResponse().getHeader(HttpHeaders.SET_COOKIE))
                .contains("refreshToken=", "HttpOnly", "Secure", "SameSite=Strict",
                        "Path=/auth", "Max-Age=604800");
        assertThat(resultado.getResponse().getContentAsString())
                .doesNotContain(refreshCookie(resultado).getValue());
    }

    @Test
    void loginAceitaEmailComMaiusculas() throws Exception {
        login("Maria@TESTE.com", SENHA).andExpect(status().isOk());
    }

    @Test
    void loginComSenhaErradaRetorna401() throws Exception {
        login(EMAIL, "errada")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Email ou senha inválidos"));
    }

    @Test
    void loginComEmailDesconhecidoRetornaAMesmaMensagem() throws Exception {
        login("ninguem@teste.com", SENHA)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Email ou senha inválidos"));
    }

    @Test
    void usuarioInativoNaoEntra() throws Exception {
        desativarUsuario();

        login(EMAIL, SENHA).andExpect(status().isUnauthorized());
    }

    @Test
    void loginComDadosInvalidosRetorna400() throws Exception {
        login("nao-e-email", "")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos").isArray());
    }

    // ---------- refresh ----------

    @Test
    void refreshRotacionaOToken() throws Exception {
        var antigo = entrar();

        var resultado = refresh(antigo).andExpect(status().isOk()).andReturn();
        var novo = refreshCookie(resultado);

        assertThat(novo.getValue()).isNotEqualTo(antigo.getValue());
        refresh(novo).andExpect(status().isOk());
    }

    @Test
    void refreshTokenUsadoDuasVezesERecusado() throws Exception {
        var cookie = entrar();

        refresh(cookie).andExpect(status().isOk());
        refresh(cookie).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshSemCookieRetorna401() throws Exception {
        mvc.perform(post("/auth/refresh")).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshComTokenInventadoRetorna401() throws Exception {
        refresh(new Cookie("refreshToken", "inventado")).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshExpiradoRetorna401() throws Exception {
        var cookie = entrar();
        jdbc.update("UPDATE refresh_token SET expira_em = NOW() - INTERVAL '1 minute'");

        refresh(cookie).andExpect(status().isUnauthorized());
    }

    @Test
    void usuarioInativoNaoRenovaASessao() throws Exception {
        var cookie = entrar();
        desativarUsuario();

        refresh(cookie).andExpect(status().isUnauthorized());
    }

    @Test
    void bancoNaoGuardaOTokenEmTextoPuro() throws Exception {
        var cookie = entrar();

        assertThat(tokenRepository.findAll())
                .singleElement()
                .satisfies(t -> assertThat(t.getTokenHash())
                        .hasSize(64)
                        .isNotEqualTo(cookie.getValue()));
    }

    @Test
    void duasRenovacoesSimultaneasSoUmaVence() throws Exception {
        var token = authService.login(new LoginRequest(EMAIL, SENHA)).refreshToken();
        var largada = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var tentativas = new ArrayList<Future<Boolean>>();
            for (int i = 0; i < 2; i++) {
                tentativas.add(executor.submit(() -> {
                    largada.await();
                    try {
                        authService.renovar(token);
                        return true;
                    } catch (BadCredentialsException e) {
                        return false;
                    }
                }));
            }
            largada.countDown();

            var resultados = new ArrayList<Boolean>();
            for (var tentativa : tentativas) {
                resultados.add(tentativa.get(10, TimeUnit.SECONDS));
            }
            assertThat(resultados).containsExactlyInAnyOrder(true, false);
        } finally {
            executor.shutdownNow();
        }
    }

    // ---------- logout ----------

    @Test
    void logoutRevogaOTokenELimpaOCookie() throws Exception {
        var resultado = login(EMAIL, SENHA).andReturn();
        var cookie = refreshCookie(resultado);

        var saida = mvc.perform(post("/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken(resultado))
                        .cookie(cookie))
                .andExpect(status().isNoContent())
                .andReturn();

        assertThat(saida.getResponse().getHeader(HttpHeaders.SET_COOKIE))
                .contains("refreshToken=;", "Max-Age=0", "Path=/auth");
        refresh(cookie).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutSemAccessTokenRetorna401ENaoRevoga() throws Exception {
        var cookie = entrar();

        mvc.perform(post("/auth/logout").cookie(cookie)).andExpect(status().isUnauthorized());

        refresh(cookie).andExpect(status().isOk());
    }

    @Test
    void logoutSemCookieRetorna204() throws Exception {
        var resultado = login(EMAIL, SENHA).andReturn();

        mvc.perform(post("/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken(resultado)))
                .andExpect(status().isNoContent());
    }

    // ---------- apoio ----------

    private ResultActions login(String email, String senha) throws Exception {
        return mvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "senha": "%s"}
                        """.formatted(email, senha)));
    }

    private Cookie entrar() throws Exception {
        return refreshCookie(login(EMAIL, SENHA).andExpect(status().isOk()).andReturn());
    }

    private ResultActions refresh(Cookie cookie) throws Exception {
        return mvc.perform(post("/auth/refresh").cookie(cookie));
    }

    private Cookie refreshCookie(MvcResult resultado) {
        return resultado.getResponse().getCookie("refreshToken");
    }

    private String accessToken(MvcResult resultado) throws Exception {
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.accessToken");
    }

    private void desativarUsuario() {
        jdbc.update("UPDATE usuario SET ativo = FALSE WHERE id = ?", usuario.getId());
    }
}
