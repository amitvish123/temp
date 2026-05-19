package com.examcontest.qpc.NICIntegration;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.security.PublicKey;

@Component
@Slf4j
public class ExternalTokenValidator {

    private final PublicKey portalAPublicKey;

    // ✅ Constructor injection only — no @Autowired on field
    public ExternalTokenValidator(@Qualifier("portalAPublicKey2") PublicKey portalAPublicKey) {
        this.portalAPublicKey = portalAPublicKey;
        log.info("Loaded public key - Algorithm: {}, Format: {}",
                portalAPublicKey.getAlgorithm(),   // should print: RSA
                portalAPublicKey.getFormat());       // should print: X.509
    }

    public Claims validateExternalToken(String token) {

        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Token must not be null or empty");
        }

        try {
            return Jwts.parser()
                    .verifyWith(portalAPublicKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

        } catch (io.jsonwebtoken.ExpiredJwtException e) {
            throw new RuntimeException("Token has expired. Please re-login from Portal A.", e);

        } catch (io.jsonwebtoken.security.SignatureException e) {
            log.info("certificate is, {}",  portalAPublicKey.getClass());
            throw new RuntimeException("Token signature is invalid. Token may be tampered or wrong public key.", e);

        } catch (io.jsonwebtoken.MalformedJwtException e) {
            throw new RuntimeException("Token is malformed. Not a valid JWT format.", e);

        } catch (io.jsonwebtoken.UnsupportedJwtException e) {
            throw new RuntimeException("Token type is unsupported.", e);

        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Token is null or empty.", e);
        }
    }
}