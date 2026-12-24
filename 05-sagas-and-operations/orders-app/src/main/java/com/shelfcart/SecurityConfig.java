package com.shelfcart;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
class SecurityConfig {
    /**
     * Adding the OAuth2 client put Spring Security on the classpath, which locks
     * every endpoint by default. The shop API stays open here, as it was in the
     * monolith: securing it for end users is a separate change from the migration.
     */
    @Bean
    SecurityFilterChain shopApi(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                .csrf(csrf -> csrf.disable())
                .build();
    }
}
