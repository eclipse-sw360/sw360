/*
 * Copyright Siemens Healthineers AG, 2026. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.rest.resourceserver.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Arrays;
// import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class UiCustomizationClientExemption {
    private final Set<String> clientIds;
    // private final String issuer;
    // private final String audience;

    public UiCustomizationClientExemption(
            @Value("${sw360.ui-customization.exempt-client-ids:}") String clientIds
            // , @Value("${sw360.ui-customization.exempt-issuer:}") String issuer
            // , @Value("${sw360.ui-customization.exempt-audience:}") String audience
    ) {
        this.clientIds = Arrays.stream(clientIds.split(","))
                .map(String::trim)
                .filter(id -> !id.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
        // this.issuer = issuer.trim();
        // this.audience = audience.trim();
        // if (!this.clientIds.isEmpty() && (this.issuer.isEmpty() || this.audience.isEmpty())) {
        //     throw new IllegalStateException("UI customization client exemptions require an issuer and audience");
        // }
    }

    public boolean isExempt() {
        Authentication authentication = SecurityContextHolder.getContextHolderStrategy().getContext().getAuthentication();
        if (clientIds.isEmpty() || !(authentication instanceof JwtAuthenticationToken jwtAuthentication)
                || !authentication.isAuthenticated()) {
            return false;
        }
        Jwt jwt = jwtAuthentication.getToken();
        Object clientId = jwt.getClaims().get("azp");
        // Object tokenAudience = jwt.getClaims().get("aud");
        // boolean matchesAudience = audience.equals(tokenAudience)
        //         || (tokenAudience instanceof Collection<?> values && values.contains(audience));
        // if (jwt.getIssuer() == null || !issuer.equals(jwt.getIssuer().toString()) || !matchesAudience) return false;
        return clientId instanceof String id && clientIds.contains(id)
                && "Bearer".equals(jwt.getClaims().get("typ"));
    }
}
