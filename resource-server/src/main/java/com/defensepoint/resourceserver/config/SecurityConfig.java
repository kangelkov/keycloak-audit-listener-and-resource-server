package com.defensepoint.resourceserver.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Resource server that validates JWTs issued by Keycloak.
 * - /hello/all is public
 * - /hello/user requires a valid bearer token
 * - Pincode APIs remain public per the task (only /hello/user must be secured)
 *   -> change as needed by business requirement.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .headers(h -> h
                        .xssProtection(Customizer.withDefaults())
                        .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'none'"))
                        .frameOptions(f -> f.sameOrigin())
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/hello/all").permitAll()
                        .requestMatchers("/hello/user").authenticated()
                        .requestMatchers("/h2-console/**").permitAll()
                        .requestMatchers("/api/**").permitAll()
                        .anyRequest().permitAll()
                )
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));

        http.headers(h -> h.frameOptions(f -> f.sameOrigin()));

        return http.build();
    }
}
