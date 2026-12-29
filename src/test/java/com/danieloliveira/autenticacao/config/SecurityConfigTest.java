package com.danieloliveira.autenticacao.config;

import com.danieloliveira.autenticacao.controller.TaskController;
import com.danieloliveira.autenticacao.exception.GlobalExceptionHandler;
import com.danieloliveira.autenticacao.mapper.TaskMapper;
import com.danieloliveira.autenticacao.repository.TaskRepository;
import com.danieloliveira.autenticacao.service.TaskService;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TaskController.class)
@Import({
        SecurityConfig.class,
        TaskService.class,
        TaskMapper.class,
        GlobalExceptionHandler.class,
        SecurityConfigTest.JwtTestConfiguration.class
})
class SecurityConfigTest {

    private static final String ISSUER = "https://issuer.example.test/realm";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @MockitoBean
    private TaskRepository taskRepository;

    @BeforeEach
    void setUp() {
        when(taskRepository.findByUserId(eq("user-123"), any(Pageable.class)))
                .thenReturn(Page.empty());
    }

    @Test
    void requestWithoutTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/tasks"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedTokenWithoutAnAllowedRoleReturnsForbidden() throws Exception {
        mockMvc.perform(get("/tasks")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken("OTHER", ISSUER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void tokenWithAllowedRoleCanAccessTheEndpoint() throws Exception {
        mockMvc.perform(get("/tasks")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken("USER", ISSUER)))
                .andExpect(status().isOk());
    }

    @Test
    void tokenWithIncorrectIssuerIsRejected() throws Exception {
        mockMvc.perform(get("/tasks")
                        .header(HttpHeaders.AUTHORIZATION,
                                bearerToken("USER", "https://wrong-issuer.example.test/realm")))
                .andExpect(status().isUnauthorized());
    }

    private String bearerToken(String role, String issuer) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("user-123")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .claim("realm_access", Map.of("roles", List.of(role)))
                .build();

        return "Bearer " + jwtEncoder.encode(
                JwtEncoderParameters.from(
                        org.springframework.security.oauth2.jwt.JwsHeader.with(MacAlgorithm.HS256).build(),
                        claims))
                .getTokenValue();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class JwtTestConfiguration {

        private static final SecretKey SECRET_KEY = new SecretKeySpec(
                "01234567890123456789012345678901".getBytes(StandardCharsets.UTF_8),
                "HmacSHA256");

        @Bean
        JwtDecoder jwtDecoder() {
            NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(SECRET_KEY)
                    .macAlgorithm(MacAlgorithm.HS256)
                    .build();
            decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
            return decoder;
        }

        @Bean
        JwtEncoder jwtEncoder() {
            return new NimbusJwtEncoder(new ImmutableSecret<>(SECRET_KEY));
        }
    }
}
