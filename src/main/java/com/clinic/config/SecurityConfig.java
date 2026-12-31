package com.clinic.config;

import com.clinic.security.JwtFilter;


import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private static final String[] DOCS = {
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/v3/api-docs/**"
    };

    private final JwtFilter jwtFilter;

    @Value("${app.docs.enabled:false}")
    private boolean docsEnabled;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        http
                .csrf(AbstractHttpConfigurer::disable)

                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                .authorizeHttpRequests(auth -> {

                    auth.requestMatchers(
                            HttpMethod.POST,
                            "/api/v1/auth/login",
                            "/api/v1/auth/refresh",
                            "/api/v1/auth/logout"
                    ).permitAll();

                    auth.requestMatchers("/api/v1/auth/me").authenticated();
                    auth.requestMatchers(HttpMethod.GET, "/api/v1/events/stream").hasAnyRole("DOCTOR", "STAFF");

                    auth.requestMatchers(
                            "/actuator/health",
                            "/actuator/health/**"
                    ).permitAll();

                    auth.requestMatchers("/actuator/**").denyAll();

                    if (docsEnabled) {
                        auth.requestMatchers(DOCS).permitAll();
                    } else {
                        auth.requestMatchers(DOCS).denyAll();
                    }

                    auth.requestMatchers(
                            HttpMethod.GET,
                            "/api/v1/booking/availability",
                            "/public/prescriptions/*/pdf"
                    ).permitAll();

                    auth.requestMatchers(
                            HttpMethod.POST,
                            "/api/v1/booking/otp/send",
                            "/api/v1/booking/otp/verify",
                            "/api/v1/booking"
                    ).permitAll();

                    auth.requestMatchers(
                            "/api/v1/webhooks/twilio/**"
                    ).permitAll();

                    // Public landing page
                    auth.requestMatchers(
                            HttpMethod.GET,
                            "/",
                            "/index",
                            "/landing-page",
                            "/templates/**",
                            "/favicon.ico",
                            "/css/**",
                            "/js/**",
                            "/landing-ui/**"
                    ).permitAll();

                    auth.requestMatchers("/api/**").authenticated();
                    auth.requestMatchers("/admin", "/admin/**")
                            .hasRole("ADMIN");

                    auth.requestMatchers("/doctor", "/doctor/**")
                            .hasRole("DOCTOR");

                    auth.requestMatchers("/staff", "/staff/**")
                            .hasRole("STAFF");
                    // Everything not explicitly permitted is denied
                    auth.anyRequest().denyAll();
                })

                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)
                        )
                )


                .addFilterBefore(
                        jwtFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    @Bean
    public FilterRegistrationBean<JwtFilter> jwtFilterRegistration(
            JwtFilter filter
    ) {
        FilterRegistrationBean<JwtFilter> registration =
                new FilterRegistrationBean<>(filter);

        registration.setEnabled(false);

        return registration;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authenticationConfiguration
    ) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }
}
