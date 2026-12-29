package com.danieloliveira.autenticacao.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KeycloakJwtAuthenticationConverterTest {

    private final JwtAuthenticationConverter converter =
            new KeycloakJwtAuthenticationConverter().jwtAuthenticationConverter();

    @Test
    void extractsUserRole() {
        assertAuthorities(List.of("USER"), "ROLE_USER");
    }

    @Test
    void extractsManagerRole() {
        assertAuthorities(List.of("MANAGER"), "ROLE_MANAGER");
    }

    @Test
    void extractsAdminRole() {
        assertAuthorities(List.of("ADMIN"), "ROLE_ADMIN");
    }

    @Test
    void extractsMultipleRoles() {
        assertAuthorities(List.of("USER", "MANAGER", "ADMIN"),
                "ROLE_USER", "ROLE_MANAGER", "ROLE_ADMIN");
    }

    @Test
    void returnsNoAuthoritiesWhenRealmAccessIsMissing() {
        assertEquals(List.of(), roleAuthorities(jwt(Map.of())));
    }

    @Test
    void returnsNoAuthoritiesWhenRolesAreMissing() {
        Jwt jwt = jwt(Map.of("realm_access", Map.of()));

        assertEquals(List.of(), roleAuthorities(jwt));
    }

    private void assertAuthorities(List<String> roles, String... expected) {
        Jwt jwt = jwt(Map.of("realm_access", Map.of("roles", roles)));

        assertEquals(List.of(expected), roleAuthorities(jwt));
    }

    private List<String> roleAuthorities(Jwt jwt) {
        Collection<GrantedAuthority> authorities = converter.convert(jwt).getAuthorities();
        return authorities.stream()
                .map(GrantedAuthority::getAuthority).filter(Objects::nonNull)
                .filter(authority -> authority.startsWith("ROLE_"))
                .toList();
    }

    private Jwt jwt(Map<String, Object> claims) {
        Instant now = Instant.now();
        return Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("user-123")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(60))
                .claims(jwtClaims -> jwtClaims.putAll(claims))
                .build();
    }
}
