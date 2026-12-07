package ma.enset.orderservice.interceptors;

import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class FeignInterceptorTest {

    private final FeignInterceptor interceptor = new FeignInterceptor();

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void leJwtDeLUtilisateurEstRenvoyeDansLEnTeteAuthorization() {
        Jwt jwt = new Jwt("le-jeton-de-user1", Instant.now(), Instant.now().plusSeconds(300),
                Map.of("alg", "none"), Map.of("preferred_username", "user1"));
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        RequestTemplate template = new RequestTemplate();

        interceptor.apply(template);

        assertThat(template.headers().get("Authorization")).containsExactly("Bearer le-jeton-de-user1");
    }

    @Test
    void sansUtilisateurAuthentifieAucunEnTeteNEstAjoute() {
        RequestTemplate template = new RequestTemplate();
        interceptor.apply(template);
        assertThat(template.headers()).doesNotContainKey("Authorization");
    }
}
