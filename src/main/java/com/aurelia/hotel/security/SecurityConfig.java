package com.aurelia.hotel.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtFilter jwtFilter;

    public SecurityConfig(JwtFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        return http

                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        ))

                .authorizeHttpRequests(auth -> auth

                        // Public Endpoints
                        .requestMatchers("/auth/**")
                        .permitAll()

                        .requestMatchers("/users", "/users/**")
                        .authenticated()

                        .requestMatchers(HttpMethod.POST, "/menu/options")
                        .hasAuthority("ADMIN")

                        .requestMatchers(HttpMethod.PUT, "/menu/options")
                        .hasAuthority("ADMIN")

                        .requestMatchers(HttpMethod.DELETE, "/menu/options")
                        .hasAuthority("ADMIN")

                        .requestMatchers(HttpMethod.POST, "/tax-categories/**")
                        .hasAuthority("ADMIN")

                        .requestMatchers(HttpMethod.PUT, "/tax-categories/**")
                        .hasAuthority("ADMIN")

                        .requestMatchers(HttpMethod.DELETE, "/tax-categories/**")
                        .hasAuthority("ADMIN")

                        .requestMatchers(HttpMethod.POST, "/department-printers/**")
                        .hasAuthority("ADMIN")

                        .requestMatchers(HttpMethod.PUT, "/department-printers/**")
                        .hasAuthority("ADMIN")

                        .requestMatchers(HttpMethod.DELETE, "/department-printers/**")
                        .hasAuthority("ADMIN")

                        .requestMatchers("/department-printers/**")
                        .hasAnyAuthority("ADMIN", "STAFF")

                        .requestMatchers("/tax-categories/**")
                        .hasAnyAuthority("ADMIN", "STAFF")

                        // Admin + Staff
                        .requestMatchers("/menu/**")
                        .hasAnyAuthority("ADMIN", "STAFF")

                        .requestMatchers("/orders/**")
                        .hasAnyAuthority("ADMIN", "STAFF")

                        // Everything else
                        .anyRequest()
                        .authenticated()
                )

                .addFilterBefore(
                        jwtFilter,
                        UsernamePasswordAuthenticationFilter.class
                )

                .build();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration
    ) throws Exception {

        return configuration.getAuthenticationManager();
    }
}