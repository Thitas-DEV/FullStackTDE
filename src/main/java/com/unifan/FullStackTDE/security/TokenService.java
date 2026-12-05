package com.unifan.FullStackTDE.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTCreationException;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.unifan.FullStackTDE.model.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
public class TokenService {

    public static final long EXPIRATION_SECONDS = 7200L;

    @Value("${api.security.token.secret:my-secret-key-tde}")
    private String secret;

    public String generateToken(User user) {
        return generateToken(user, null);
    }

    public String generateToken(User user, Integer roleId) {
        try {
            Algorithm algorithm = Algorithm.HMAC256(secret);
            var builder = JWT.create()
                    .withIssuer("fullstacktde")
                    .withSubject(user.getEmail())
                    .withExpiresAt(genExpirationDate());
            if (user.getRole() != null) {
                builder.withClaim("role", user.getRole().name());
            }
            if (roleId != null) {
                builder.withClaim("roleId", roleId);
            }
            return builder.sign(algorithm);
        } catch (JWTCreationException exception) {
            throw new RuntimeException("Error while generating token", exception);
        }
    }

    public String validateToken(String token) {
        try {
            Algorithm algorithm = Algorithm.HMAC256(secret);
            return JWT.require(algorithm)
                    .withIssuer("fullstacktde")
                    .build()
                    .verify(token)
                    .getSubject();
        } catch (JWTVerificationException exception) {
            return "";
        }
    }

    private Instant genExpirationDate() {
        return Instant.now().plus(Duration.ofSeconds(EXPIRATION_SECONDS));
    }
}
