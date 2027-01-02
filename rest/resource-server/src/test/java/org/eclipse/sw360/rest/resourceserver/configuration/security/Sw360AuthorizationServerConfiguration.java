/*
 * Copyright Siemens AG, 2017,2024. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.rest.resourceserver.configuration.security;

import lombok.RequiredArgsConstructor;
import org.eclipse.sw360.rest.common.security.Sw360GrantedAuthority;
import org.eclipse.sw360.rest.resourceserver.core.SimpleAuthenticationEntryPoint;
import org.eclipse.sw360.rest.resourceserver.security.basic.Sw360CustomUserDetailsService;
import org.eclipse.sw360.rest.resourceserver.security.basic.Sw360UserAuthenticationProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.List;

@Profile("SECURITY_MOCK")
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class Sw360AuthorizationServerConfiguration {

    @Order(1)
    @Bean
    public SecurityFilterChain appSecurity(HttpSecurity httpSecurity) {
        SimpleAuthenticationEntryPoint saep = new SimpleAuthenticationEntryPoint();
        httpSecurity.authorizeHttpRequests(
                authz -> authz
                        .requestMatchers(HttpMethod.GET, "/api/health").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/version").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/info").permitAll()
                        .anyRequest().authenticated()
        ).oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                .decoder(MockOAuth2Tokens.decoder())
                                .jwtAuthenticationConverter(adminAuthenticationConverter()))
                        .authenticationEntryPoint(saep))
                .exceptionHandling(x -> x.authenticationEntryPoint(saep))
                .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"));
        return httpSecurity.build();
    }

    private static JwtAuthenticationConverter adminAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(
                jwt -> List.of(new SimpleGrantedAuthority(Sw360GrantedAuthority.ADMIN.getAuthority())));
        return converter;
    }

    @Autowired
    public void authenticationManagerBuilder(AuthenticationManagerBuilder authenticationManagerBuilder,
            PasswordEncoder passwordEncoder, Sw360CustomUserDetailsService userDetailsService) {
        authenticationManagerBuilder.authenticationProvider(
                new Sw360UserAuthenticationProvider(passwordEncoder, userDetailsService));
    }

}
