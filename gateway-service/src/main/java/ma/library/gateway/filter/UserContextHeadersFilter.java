package ma.library.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Propage l'identité de l'utilisateur authentifié vers les microservices
 * via des en-têtes X-User-*. Les en-têtes envoyés par le client sont supprimés
 * pour empêcher toute usurpation d'identité.
 */
@Component
public class UserContextHeadersFilter implements GlobalFilter, Ordered {

    public static final String USER_NAME = "X-User-Name";
    public static final String USER_EMAIL = "X-User-Email";
    public static final String USER_ROLES = "X-User-Roles";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest cleaned = exchange.getRequest().mutate()
                .headers(h -> {
                    h.remove(USER_NAME);
                    h.remove(USER_EMAIL);
                    h.remove(USER_ROLES);
                })
                .build();
        ServerWebExchange cleanedExchange = exchange.mutate().request(cleaned).build();

        return ReactiveSecurityContextHolder.getContext()
                .map(SecurityContext::getAuthentication)
                .filter(JwtAuthenticationToken.class::isInstance)
                .cast(JwtAuthenticationToken.class)
                .map(auth -> withUserHeaders(cleanedExchange, auth.getToken()))
                .defaultIfEmpty(cleanedExchange)
                .flatMap(chain::filter);
    }

    private ServerWebExchange withUserHeaders(ServerWebExchange exchange, Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        String email = jwt.getClaimAsString("email");
        ServerHttpRequest request = exchange.getRequest().mutate()
                .header(USER_NAME, jwt.getSubject())
                .header(USER_EMAIL, email == null ? "" : email)
                .header(USER_ROLES, roles == null ? "" : String.join(",", roles))
                .build();
        return exchange.mutate().request(request).build();
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
