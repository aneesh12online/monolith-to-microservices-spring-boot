package com.shelfcart.inventory;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.restclient.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.client.OAuth2ClientHttpRequestInterceptor;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
@EnableResilientMethods
class InventoryClientConfig {
    @Bean
    RestClient inventoryClient(RestClient.Builder builder,
            @Value("${shelfcart.inventory.url}") String url) {
        return builder.baseUrl(url).build();
    }

    @Bean
    CircuitBreaker inventoryBreaker() {
        return CircuitBreaker.of("inventory", CircuitBreakerConfig.custom()
                .slidingWindowSize(10)
                .minimumNumberOfCalls(5)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(10))
                // "No stock" is an answer, not a failure of the service.
                .ignoreExceptions(HttpClientErrorException.class)
                .build());
    }

    /** Adds a client-credentials token to every call made by the client above. */
    @Bean
    @ConditionalOnBooleanProperty(name = "shelfcart.inventory.authenticate",
            matchIfMissing = true)
    RestClientCustomizer bearerToken(ClientRegistrationRepository registrations,
            OAuth2AuthorizedClientService clients) {
        var interceptor = new OAuth2ClientHttpRequestInterceptor(
                new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, clients));
        interceptor.setClientRegistrationIdResolver(request -> "inventory");
        return builder -> builder.requestInterceptor(interceptor);
    }
}
