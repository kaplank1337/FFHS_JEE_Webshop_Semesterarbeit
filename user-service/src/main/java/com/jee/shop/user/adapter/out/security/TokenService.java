package com.jee.shop.user.adapter.out.security;

import com.jee.shop.user.configuration.ConfigService;
import com.jee.shop.user.application.dto.TokenPayload;
import com.jee.shop.user.domain.model.UserRole;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * JWT Token Service.
 * Generates and validates JWT Bearer tokens for authentication.
 *
 * Lernziel: CDI @ApplicationScoped, JWT, Security, Stateless Authentication
 */
@ApplicationScoped
public class TokenService implements com.jee.shop.user.application.port.out.TokenPort {

    private static final Logger logger = LoggerFactory.getLogger(TokenService.class);

    private static final String ALGORITHM = "HS256";
    private static final String HEADER = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final ObjectMapper JSON = new ObjectMapper()
            .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);

    @Inject
    private ConfigService configService;

    /**
     * Generates a JWT token for a user.
     *
     * @param userId the user ID
     * @param username the username
     * @param role the user role
     * @return JWT token
     */
    public String generateToken(UUID userId, String username, UserRole role) {
        logger.info("Generating token for user: {}", username);

        long now = System.currentTimeMillis() / 1000;
        long expirationSeconds = configService.getJwtExpirationSeconds();
        long expiresAt = now + expirationSeconds;

        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("sub", userId.toString());
        claims.put("username", username);
        claims.put("role", role.name());
        claims.put("iat", now);
        claims.put("exp", expiresAt);

        try {
            String payload = JSON.writeValueAsString(claims);
            String header = Base64.getUrlEncoder().withoutPadding().encodeToString(
                    HEADER.getBytes(StandardCharsets.UTF_8));
            String payloadEncoded = Base64.getUrlEncoder().withoutPadding().encodeToString(
                    payload.getBytes(StandardCharsets.UTF_8));

            String message = header + "." + payloadEncoded;

            String signature = generateSignature(message);
            String token = message + "." + signature;

            logger.debug("Token generated successfully");
            return token;

        } catch (Exception e) {
            logger.error("Error generating token", e);
            throw new RuntimeException("Failed to generate token", e);
        }
    }

    /**
     * Validates a JWT token and extracts the payload.
     *
     * @param token the JWT token
     * @return TokenPayload if valid, null if invalid
     */
    public TokenPayload validateToken(String token) {
        logger.debug("Validating token");

        try {
            // Remove "Bearer " prefix if present
            if (token.startsWith("Bearer ")) {
                token = token.substring(7);
            }

            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                logger.warn("Invalid token format");
                return null;
            }

            String header = parts[0];
            String payload = parts[1];
            String signature = parts[2];

            // Verify signature
            String message = header + "." + payload;
            String expectedSignature = generateSignature(message);

            if (!MessageDigest.isEqual(
                    signature.getBytes(StandardCharsets.UTF_8),
                    expectedSignature.getBytes(StandardCharsets.UTF_8))) {
                logger.warn("Invalid token signature");
                return null;
            }

            // Decode and parse payload
            String payloadJson = new String(
                    Base64.getUrlDecoder().decode(payload),
                    StandardCharsets.UTF_8
            );

            TokenPayload tokenPayload = parsePayload(payloadJson);

            // Check expiration
            if (tokenPayload.getExp() < System.currentTimeMillis() / 1000) {
                logger.warn("Token expired");
                return null;
            }

            logger.debug("Token valid");
            return tokenPayload;

        } catch (Exception e) {
            logger.warn("Error validating token", e);
            return null;
        }
    }

    /**
     * Generates HMAC-SHA256 signature for JWT.
     *
     * @param message the message to sign (header.payload)
     * @return Base64 URL-encoded signature
     */
    private String generateSignature(String message) throws Exception {
        String secret = configService.getJwtSecret();

        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKey = new SecretKeySpec(
                secret.getBytes(StandardCharsets.UTF_8),
                0,
                secret.getBytes(StandardCharsets.UTF_8).length,
                "HmacSHA256"
        );

        mac.init(secretKey);
        byte[] signatureBytes = mac.doFinal(message.getBytes(StandardCharsets.UTF_8));

        return Base64.getUrlEncoder().withoutPadding().encodeToString(signatureBytes);
    }

    /**
     * Parses the JWT payload JSON. All claims are read with a real JSON parser, so
     * user-controlled values such as the username cannot override other claims.
     *
     * @param payloadJson the JSON payload
     * @return TokenPayload object
     */
    private TokenPayload parsePayload(String payloadJson) throws Exception {
        JsonNode claims = JSON.readTree(payloadJson);
        if (!claims.isObject()
                || !claims.path("sub").isTextual()
                || !claims.path("role").isTextual()
                || !claims.path("exp").canConvertToLong()) {
            throw new IllegalArgumentException("Token payload is missing required claims");
        }

        TokenPayload payload = new TokenPayload();
        payload.setSub(UUID.fromString(claims.get("sub").asText()));
        payload.setUsername(claims.path("username").asText(null));
        payload.setRole(UserRole.valueOf(claims.get("role").asText()));
        payload.setExp(claims.get("exp").asLong());
        return payload;
    }
}
