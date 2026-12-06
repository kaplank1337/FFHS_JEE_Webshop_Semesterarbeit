-- V2__Insert_admin_user.sql
-- Seed data: Insert admin user

-- Demo password "admin123", hashed like PasswordEncoder does (Base64 of 16-byte salt + salted SHA-256).
-- Demo account only: change this password before any real deployment.
-- ON CONFLICT keeps the migration safe for databases that already contain an "admin" account.
INSERT INTO app_user."user" (
    id,
    username,
    email,
    password_hash,
    first_name,
    last_name,
    role,
    created_at
) VALUES (
    '550e8400-e29b-41d4-a716-446655440000'::UUID,
    'admin',
    'admin@webshop.local',
    'XzqcHnstQKjG4fCTK31Urr6uwA6YALmfpggxX++t78r5nuHY8Ls2sjC2rbELbLfm',
    'Admin',
    'User',
    'ADMIN',
    CURRENT_TIMESTAMP
) ON CONFLICT DO NOTHING;

