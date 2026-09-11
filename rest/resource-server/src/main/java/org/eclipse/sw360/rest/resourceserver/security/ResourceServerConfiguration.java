/*
 * Copyright Siemens AG, 2017-2018,2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.rest.resourceserver.security;

import com.nimbusds.jwt.JWTParser;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.eclipse.sw360.rest.common.security.jwt.JwtIssuer;
import org.eclipse.sw360.rest.common.security.jwt.JwtIssuerSupport;
import org.eclipse.sw360.rest.common.security.jwt.Sw360JwtIssuerProperties;
import org.eclipse.sw360.rest.resourceserver.core.SimpleAuthenticationEntryPoint;
import org.eclipse.sw360.rest.resourceserver.security.apiToken.ApiTokenAuthenticationFilter;
import org.eclipse.sw360.rest.resourceserver.security.apiToken.ApiTokenAuthenticationProvider;
import org.eclipse.sw360.rest.resourceserver.security.basic.Sw360CustomUserDetailsService;
import org.eclipse.sw360.rest.resourceserver.security.basic.Sw360UserAuthenticationProvider;
import org.eclipse.sw360.rest.resourceserver.security.jwt.Sw360JWTAccessTokenConverter;
import org.eclipse.sw360.rest.resourceserver.user.Sw360UserService;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Unmodifiable;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationManagerResolver;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.oauth2.server.resource.authentication.JwtIssuerAuthenticationManagerResolver;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.header.writers.XXssProtectionHeaderWriter;

import java.text.ParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import static org.eclipse.sw360.rest.common.security.TokenCapabilityAuthorities.*;
import static org.eclipse.sw360.rest.resourceserver.filter.EndpointsFilter.SECURITY_USER_EXEMPT_ENDPOINTS_DELETE;
import static org.eclipse.sw360.rest.resourceserver.filter.EndpointsFilter.SECURITY_USER_EXEMPT_ENDPOINTS_POST;

@Profile("!SECURITY_MOCK")
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@EnableConfigurationProperties(Sw360JwtIssuerProperties.class)
@RequiredArgsConstructor
public class ResourceServerConfiguration {

    private static final String[] PUBLIC_SWAGGER_ENDPOINTS = {"/v3/api-docs/**", "/swagger-ui/**", "/index.html",
            "/docs/**", "/mkdocs/**"};

    private static final String[] PUBLIC_API_GET_ENDPOINTS = {"/api/health", "/api/version", "/api"};

    private static final String LEGACY_MANAGER_KEY = "sw360-legacy-token-without-issuer";

    private final SimpleAuthenticationEntryPoint saep;
    private final Sw360JWTAccessTokenConverter sw360JWTAccessTokenConverter;
    private final Sw360JwtIssuerProperties jwtIssuerProperties;
    private final Sw360UserService userService;
    private final Sw360CustomUserDetailsService userDetailsService;

    @Value("${springdoc.swagger-ui.require-authentication:true}")
    private boolean swaggerRequireAuthentication;

    @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri:}")
    private String fallbackIssuerUri;

    /**
     * Issuer whose JWKS validates legacy tokens that were issued without an {@code iss} claim.
     */
    @Value("${sw360.security.jwt.default-issuer-uri:http://localhost:8080/authorization}")
    private String defaultIssuerUri;

    /**
     * Allow HTTP Basic authentication to be disabled for production environments.
     * Basic auth is useful for development/testing but should be disabled in production
     * when all clients authenticate via JWT or API token.
     * Set {@code sw360.security.http-basic.enabled=false} in {@code application-prod.yml}.
     */
    @Value("${sw360.security.http-basic.enabled:true}")
    private boolean basicAuthEnabled;

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http, AuthenticationManager authenticationManager,
            AuthenticationManagerResolver<HttpServletRequest> jwtAuthenticationManagerResolver
    ) {
        ApiTokenAuthenticationFilter apiTokenAuthenticationFilter = new ApiTokenAuthenticationFilter(authenticationManager, saep);
        http.authenticationManager(authenticationManager);

        http
                .addFilterBefore(apiTokenAuthenticationFilter, BasicAuthenticationFilter.class)
                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationManagerResolver(jwtAuthenticationManagerResolver)
                        .authenticationEntryPoint(saep))
                .authorizeHttpRequests(auth -> {
                    if (!swaggerRequireAuthentication) {
                        auth.requestMatchers(HttpMethod.GET, PUBLIC_SWAGGER_ENDPOINTS).permitAll();
                    }
                    auth.requestMatchers(HttpMethod.GET, PUBLIC_API_GET_ENDPOINTS).permitAll();
                    auth.requestMatchers(HttpMethod.GET, "/api/info").hasAuthority(TOKEN_WRITE);
                    auth.requestMatchers(HttpMethod.GET, "/api/**").hasAuthority(TOKEN_READ);
                    auth.requestMatchers(HttpMethod.POST, SECURITY_USER_EXEMPT_ENDPOINTS_POST.toArray(String[]::new)).hasAuthority(TOKEN_READ);
                    auth.requestMatchers(HttpMethod.DELETE, SECURITY_USER_EXEMPT_ENDPOINTS_DELETE.toArray(String[]::new)).hasAuthority(TOKEN_READ);
                    auth.requestMatchers(HttpMethod.POST, "/api/**").hasAuthority(TOKEN_WRITE);
                    auth.requestMatchers(HttpMethod.PUT, "/api/**").hasAuthority(TOKEN_WRITE);
                    auth.requestMatchers(HttpMethod.DELETE, "/api/**").hasAuthority(TOKEN_WRITE);
                    auth.requestMatchers(HttpMethod.PATCH, "/api/**").hasAuthority(TOKEN_WRITE);
                })
                .exceptionHandling(x -> x.authenticationEntryPoint(saep))
                .headers(headers -> headers.xssProtection(xXssConfig -> xXssConfig.headerValue(XXssProtectionHeaderWriter.HeaderValue.DISABLED))
                        .contentSecurityPolicy(cps -> cps.policyDirectives("script-src 'self'")))
                // Keep CSRF enabled by default and ignore stateless API endpoints using Authorization headers.
                .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"));

        if (basicAuthEnabled) {
            http.httpBasic(basic -> basic.authenticationEntryPoint(saep));
        } else {
            http.httpBasic(AbstractHttpConfigurer::disable);
        }

        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager() {
        ApiTokenAuthenticationProvider apiTokenAuthenticationProvider = new ApiTokenAuthenticationProvider(userService);
        Sw360UserAuthenticationProvider sw360UserAuthenticationProvider =
                new Sw360UserAuthenticationProvider(passwordEncoder(), userDetailsService);
        return new ProviderManager(List.of(apiTokenAuthenticationProvider, sw360UserAuthenticationProvider));
    }

    @Bean
    public AuthenticationManagerResolver<HttpServletRequest> jwtAuthenticationManagerResolver() {
        Map<String, JwtIssuer> trustedIssuers = trustedIssuers();
        ConcurrentMap<String, AuthenticationManager> managers = new ConcurrentHashMap<>();

        AuthenticationManagerResolver<HttpServletRequest> byIssuer =
                new JwtIssuerAuthenticationManagerResolver(issuer -> {
                    JwtIssuer entry = trustedIssuers.get(issuer);
                    if (entry == null) {
                        throw new InvalidBearerTokenException("Invalid issuer");
                    }
                    return managers.computeIfAbsent(issuer, key -> jwtAuthenticationManagerForIssuer(entry));
                });

        BearerTokenResolver bearerTokenResolver = new DefaultBearerTokenResolver();
        return request -> hasIssuer(bearerTokenResolver.resolve(request))
                ? byIssuer.resolve(request)
                : managers.computeIfAbsent(LEGACY_MANAGER_KEY, key -> defaultIssuerAuthenticationManager());
    }

    /**
     * Check whether a serialized token carries an {@code iss} claim. Tokens issued by SW360 before
     * multi-issuer support was added contain no issuer and cannot be routed by
     * {@link JwtIssuerAuthenticationManagerResolver}.
     */
    private static boolean hasIssuer(String token) {
        if (token == null || token.isBlank()) {
            return true;
        }
        try {
            return JWTParser.parse(token).getJWTClaimsSet().getIssuer() != null;
        } catch (ParseException | IllegalArgumentException e) {
            return true;
        }
    }

    /**
     * Authentication manager for legacy tokens without an {@code iss} claim: uses the JWKS of the
     * default issuer and skips the issuer check. Signature and expiry are still validated.
     */
    private @NonNull AuthenticationManager defaultIssuerAuthenticationManager() {
        JwtIssuer entry = new JwtIssuer();
        entry.setIssuerUri(defaultIssuerUri);
        JwtDecoder jwtDecoder = JwtIssuerSupport.buildJwtDecoder(entry);
        if (jwtDecoder instanceof NimbusJwtDecoder nimbusJwtDecoder) {
            nimbusJwtDecoder.setJwtValidator(JwtValidators.createDefault());
        }
        return jwtAuthenticationManager(jwtDecoder);
    }

    @Contract("_ -> new")
    private @NonNull AuthenticationManager jwtAuthenticationManagerForIssuer(JwtIssuer issuer) {
        return jwtAuthenticationManager(JwtIssuerSupport.buildJwtDecoder(issuer));
    }

    @Contract("_ -> new")
    private @NonNull AuthenticationManager jwtAuthenticationManager(JwtDecoder jwtDecoder) {
        JwtAuthenticationProvider jwtAuthenticationProvider = new JwtAuthenticationProvider(jwtDecoder);
        jwtAuthenticationProvider.setJwtAuthenticationConverter(sw360JWTAccessTokenConverter);
        return new ProviderManager(jwtAuthenticationProvider);
    }

    private @NonNull @Unmodifiable Map<String, JwtIssuer> trustedIssuers() {
        Map<String, JwtIssuer> issuers = new LinkedHashMap<>(
                JwtIssuerSupport.resolveTrustedIssuers(jwtIssuerProperties, fallbackIssuerUri));
        if (issuers.isEmpty()) {
            throw new IllegalStateException("No trusted JWT issuer configured for the SW360 resource server.");
        }
        return Map.copyOf(issuers);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
