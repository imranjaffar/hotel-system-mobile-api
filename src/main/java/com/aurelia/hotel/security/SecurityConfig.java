package com.aurelia.hotel.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtFilter jwtFilter;

    public SecurityConfig(JwtFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    // ============================================================
    // SECURITY FILTER CHAIN
    // ============================================================

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        return http

                // Stateless JWT API
                .csrf(csrf -> csrf.disable())

                // Enable CORS using the configuration bean below
                .cors(cors -> cors.configurationSource(
                        corsConfigurationSource()
                ))

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        // Public login
                        .requestMatchers(
                                HttpMethod.POST,
                                "/auth/login"
                        )
                        .permitAll()

                        // Self-service password change
                        .requestMatchers(
                                HttpMethod.POST,
                                "/users/change-password"
                        )
                        .authenticated()

                        // User administration
                        .requestMatchers(
                                "/users",
                                "/users/**"
                        )
                        .hasAuthority("ADMIN")

                        // Menu option management
                        .requestMatchers(
                                HttpMethod.POST,
                                "/menu/options"
                        )
                        .hasAuthority("ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/menu/options"
                        )
                        .hasAuthority("ADMIN")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/menu/options"
                        )
                        .hasAuthority("ADMIN")

                        // Tax category management
                        .requestMatchers(
                                HttpMethod.POST,
                                "/tax-categories/**"
                        )
                        .hasAuthority("ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/tax-categories/**"
                        )
                        .hasAuthority("ADMIN")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/tax-categories/**"
                        )
                        .hasAuthority("ADMIN")

                        // Department printer management
                        .requestMatchers(
                                HttpMethod.POST,
                                "/department-printers/**"
                        )
                        .hasAuthority("ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/department-printers/**"
                        )
                        .hasAuthority("ADMIN")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/department-printers/**"
                        )
                        .hasAuthority("ADMIN")

                        // Department printer viewing
                        .requestMatchers("/department-printers/**")
                        .hasAnyAuthority("ADMIN", "MANAGER")

                        // Tax category viewing
                        .requestMatchers("/tax-categories/**")
                        .hasAnyAuthority("ADMIN", "MANAGER")

                        // Menu access
                        .requestMatchers("/menu/**")
                        .hasAnyAuthority("ADMIN", "MANAGER")

                        // Order access
                        .requestMatchers("/orders/**")
                        .hasAnyAuthority("ADMIN", "MANAGER")

                        // All remaining endpoints require authentication
                        .anyRequest()
                        .authenticated()
                )

                .addFilterBefore(
                        jwtFilter,
                        UsernamePasswordAuthenticationFilter.class
                )

                .build();
    }

    // ============================================================
    // CORS CONFIGURATION
    // ============================================================

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration = new CorsConfiguration();

        // Allow local Flutter web development.
        // Replace these origins with your actual frontend origins.
        configuration.setAllowedOrigins(List.of(
                "http://localhost:3000",
                "http://localhost:5173",
                "http://localhost:8080",
                "http://localhost:8081",
                "http://127.0.0.1:8080"
        ));

        // Allowed HTTP methods
        configuration.setAllowedMethods(List.of(
                "GET",
                "POST",
                "PUT",
                "PATCH",
                "DELETE",
                "OPTIONS"
        ));

        // Headers accepted from Flutter web
        configuration.setAllowedHeaders(List.of(
                "Authorization",
                "Content-Type",
                "Accept",
                "Origin",
                "X-Requested-With"
        ));

        // Optional response headers available to JavaScript
        configuration.setExposedHeaders(List.of(
                "Authorization",
                "Content-Disposition"
        ));

        // Bearer tokens are sent using the Authorization header.
        // Cookie-based credentials are not required.
        configuration.setAllowCredentials(false);

        // Cache browser preflight responses for one hour
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    // ============================================================
    // AUTHENTICATION MANAGER
    // ============================================================

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration
    ) throws Exception {

        return configuration.getAuthenticationManager();
    }
}