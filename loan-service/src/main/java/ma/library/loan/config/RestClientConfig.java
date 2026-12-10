package ma.library.loan.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    @LoadBalanced
    RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    RestClient bookRestClient(@LoadBalanced RestClient.Builder builder,
                              @Value("${app.book-service.url:http://book-service}") String baseUrl) {
        return builder.baseUrl(baseUrl).build();
    }
}
