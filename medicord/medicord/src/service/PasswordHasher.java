package service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

// LAYER: Service - password hashing (SHA-256, hex). Educational: use bcrypt/argon2 in production.
public final class PasswordHasher {

    /** Initial password given to accounts created from "+ Add user" (that form has no password field). */
    private static final String DEFAULT_PASSWORD = "medicord123";

    private PasswordHasher() {}

    public static String hash(String plain) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(plain.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    public static String defaultPasswordHash() {
        return hash(DEFAULT_PASSWORD);
    }
}
