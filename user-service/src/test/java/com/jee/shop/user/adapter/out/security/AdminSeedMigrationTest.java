package com.jee.shop.user.adapter.out.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Guards the admin seed migration: the stored hash must be verifiable by the real PasswordEncoder,
 * otherwise the seeded admin account could never log in.
 */
@DisplayName("Admin seed migration")
class AdminSeedMigrationTest {

    @Test
    @DisplayName("Seeded admin password hash matches the documented demo password")
    void seededHashMatchesDemoPassword() throws Exception {
        String sql;
        try (InputStream in = getClass().getResourceAsStream("/db/migration/V2__Insert_admin_user.sql")) {
            assertNotNull(in, "V2__Insert_admin_user.sql not found on classpath");
            sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }

        Matcher values = Pattern.compile("VALUES\\s*\\((.*?)\\)\\s*ON CONFLICT", Pattern.DOTALL).matcher(sql);
        assertTrue(values.find(), "VALUES clause not found");
        Matcher hash = Pattern.compile("'([A-Za-z0-9+/=]{40,})'").matcher(values.group(1));
        assertTrue(hash.find(), "password hash literal not found");

        PasswordEncoder encoder = new PasswordEncoder();
        assertTrue(encoder.matches("admin123", hash.group(1)));
        assertFalse(encoder.matches("wrong-password", hash.group(1)));
    }
}
