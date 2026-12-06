package com.jee.shop.user.adapter.out.security;

import com.jee.shop.user.configuration.ConfigService;
import com.jee.shop.user.application.dto.TokenPayload;
import com.jee.shop.user.domain.model.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * Unit Tests for TokenService.
 * Tests JWT token generation and validation.
 *
 * Lernziel: Unit Testing, Mockito, JWT Testing
 */
@DisplayName("TokenService Tests")
@ExtendWith(MockitoExtension.class)
class TokenServiceTest {

    @Mock
    private ConfigService configService;

    @InjectMocks
    private TokenService tokenService;

    private UUID testUserId;
    private String testUsername;
    private UserRole testRole;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();
        testUsername = "testuser";
        testRole = UserRole.CUSTOMER;

    }

    private void configureSigning() {
        when(configService.getJwtSecret()).thenReturn("test-secret-key-for-jwt-testing-purposes-only");
        when(configService.getJwtExpirationSeconds()).thenReturn(3600L);
    }

    @Test
    @DisplayName("Should generate valid JWT token")
    void testGenerateToken() {
        configureSigning();
        String token = tokenService.generateToken(testUserId, testUsername, testRole);

        assertNotNull(token);
        assertFalse(token.isEmpty());
        assertTrue(token.contains("."));
        assertEquals(3, token.split("\\.").length);
    }

    @Test
    @DisplayName("Should validate correct token")
    void testValidateCorrectToken() {
        configureSigning();
        String token = tokenService.generateToken(testUserId, testUsername, testRole);

        TokenPayload payload = tokenService.validateToken(token);

        assertNotNull(payload);
        assertEquals(testUserId, payload.getSub());
        assertEquals(testUsername, payload.getUsername());
        assertEquals(testRole, payload.getRole());
    }

    @Test
    @DisplayName("Should reject invalid token signature")
    void testRejectInvalidSignature() {
        configureSigning();
        String token = tokenService.generateToken(testUserId, testUsername, testRole);
        String tampered = token.substring(0, token.length() - 5) + "XXXXX";

        TokenPayload payload = tokenService.validateToken(tampered);

        assertNull(payload);
    }

    @Test
    @DisplayName("Should strip Bearer prefix from token")
    void testStripBearerPrefix() {
        configureSigning();
        String token = tokenService.generateToken(testUserId, testUsername, testRole);
        String bearerToken = "Bearer " + token;

        TokenPayload payload = tokenService.validateToken(bearerToken);

        assertNotNull(payload);
        assertEquals(testUserId, payload.getSub());
    }

    @Test
    @DisplayName("Should reject malformed token")
    void testRejectMalformedToken() {
        String malformedToken = "not.a.valid.token";

        TokenPayload payload = tokenService.validateToken(malformedToken);

        assertNull(payload);
    }

    @Test
    @DisplayName("Should include role in token")
    void testRoleInToken() {
        configureSigning();
        UserRole adminRole = UserRole.ADMIN;
        String token = tokenService.generateToken(testUserId, testUsername, adminRole);

        TokenPayload payload = tokenService.validateToken(token);

        assertNotNull(payload);
        assertEquals(adminRole, payload.getRole());
    }

    @Test
    @DisplayName("Should not let a crafted username override claims such as exp")
    void testUsernameCannotInjectClaims() {
        configureSigning();
        String evilUsername = "x\",\"exp\":99999999999,\"y\":\"";
        long before = System.currentTimeMillis() / 1000;

        String token = tokenService.generateToken(testUserId, evilUsername, testRole);
        TokenPayload payload = tokenService.validateToken(token);

        assertNotNull(payload);
        assertEquals(evilUsername, payload.getUsername());
        assertTrue(payload.getExp() >= before + 3600 && payload.getExp() <= before + 3600 + 5,
                "exp must come from the configured lifetime, was " + payload.getExp());
    }

    @Test
    @DisplayName("Should round-trip usernames with quotes and backslashes")
    void testSpecialCharactersInUsername() {
        configureSigning();
        String username = "a\"b\\c";

        TokenPayload payload = tokenService.validateToken(
                tokenService.generateToken(testUserId, username, testRole));

        assertNotNull(payload);
        assertEquals(username, payload.getUsername());
    }

    @Test
    @DisplayName("Should reject a correctly signed token without required claims")
    void testRejectTokenWithoutRequiredClaims() throws Exception {
        when(configService.getJwtSecret()).thenReturn("test-secret-key-for-jwt-testing-purposes-only");

        String token = signedToken("{\"username\":\"testuser\"}");

        assertNull(tokenService.validateToken(token));
    }

    @Test
    @DisplayName("Should reject an expired token")
    void testRejectExpiredToken() throws Exception {
        when(configService.getJwtSecret()).thenReturn("test-secret-key-for-jwt-testing-purposes-only");

        String token = signedToken("{\"sub\":\"" + testUserId + "\",\"username\":\"testuser\","
                + "\"role\":\"CUSTOMER\",\"exp\":1}");

        assertNull(tokenService.validateToken(token));
    }

    private String signedToken(String payloadJson) throws Exception {
        java.util.Base64.Encoder encoder = java.util.Base64.getUrlEncoder().withoutPadding();
        String header = encoder.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        String payload = encoder.encodeToString(payloadJson.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        String message = header + "." + payload;

        javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
        mac.init(new javax.crypto.spec.SecretKeySpec(
                "test-secret-key-for-jwt-testing-purposes-only".getBytes(java.nio.charset.StandardCharsets.UTF_8),
                "HmacSHA256"));
        String signature = encoder.encodeToString(mac.doFinal(message.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        return message + "." + signature;
    }
}

