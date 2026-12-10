package ma.library.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Routage vers les microservices enregistrés dans Eureka (lb:// = load-balancer client).
 */
@Configuration
public class RoutesConfig {

    @Bean
    RouteLocator libraryRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("auth-service", r -> r.path("/auth/**").uri("lb://auth-service"))
                .route("book-service", r -> r.path("/api/books/**").uri("lb://book-service"))
                .route("loan-service", r -> r.path("/api/loans/**").uri("lb://loan-service"))
                .route("notification-service", r -> r.path("/api/notifications/**").uri("lb://notification-service"))
                .build();
    }
}
