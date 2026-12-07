package ma.enset.inventoryservice.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.authentication.AbstractAuthenticationToken;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class JWTAuthConverterTest {

    private final JWTAuthConverter converter = new JWTAuthConverter();

    private Jwt jwt(Map<String, Object> claims) {
        return new Jwt("token", Instant.now(), Instant.now().plusSeconds(300), Map.of("alg", "none"), claims);
    }

    @Test
    void lesRolesDuRealmDeviennentDesAutorites() {
        Jwt jwt = jwt(Map.of("preferred_username", "admin1",
                "realm_access", Map.of("roles", List.of("USER", "ADMIN"))));
        AbstractAuthenticationToken authentication = converter.convert(jwt);
        Set<String> authorities = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
        assertThat(authentication.getName()).isEqualTo("admin1");
        assertThat(authorities).contains("USER", "ADMIN");
    }

    @Test
    void unJetonSansRolesNaAucuneAutoriteMetier() {
        AbstractAuthenticationToken authentication = converter.convert(jwt(Map.of("preferred_username", "service")));
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .doesNotContain("USER", "ADMIN");
    }
}
