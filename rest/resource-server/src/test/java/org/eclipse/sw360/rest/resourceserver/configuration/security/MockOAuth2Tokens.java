/*
 * Copyright SW360 Authors, 2027. Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */

package org.eclipse.sw360.rest.resourceserver.configuration.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * Stands in for the OAuth2 authorization server in the tests. It issues signed access tokens and
 * provides the decoder which verifies them, so no server has to be running. The signing key is
 * random and exists only in memory.
 */
public final class MockOAuth2Tokens {

    private static final Duration VALIDITY = Duration.ofHours(1);
    private static final SecretKey KEY = randomKey();

    private MockOAuth2Tokens() {
    }

    public static String accessTokenFor(String email) {
        return accessToken(email, KEY, Instant.now().plus(VALIDITY));
    }

    public static String expiredAccessTokenFor(String email) {
        return accessToken(email, KEY, Instant.now().minus(VALIDITY));
    }

    public static String accessTokenWithUnknownKeyFor(String email) {
        return accessToken(email, randomKey(), Instant.now().plus(VALIDITY));
    }

    static JwtDecoder decoder() {
        return NimbusJwtDecoder.withSecretKey(KEY).macAlgorithm(MacAlgorithm.HS256).build();
    }

    private static String accessToken(String email, SecretKey key, Instant expiresAt) {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(email)
                .claim("email", email)
                .issueTime(Date.from(expiresAt.minus(VALIDITY)))
                .expirationTime(Date.from(expiresAt))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        try {
            jwt.sign(new MACSigner(key));
        } catch (JOSEException e) {
            throw new IllegalStateException("Could not sign the access token for the tests.", e);
        }
        return jwt.serialize();
    }

    private static SecretKey randomKey() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return new SecretKeySpec(key, "HmacSHA256");
    }
}
