package com.kjelbotn.hmnphone.common;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Password hashing helpers. Plaintext passwords are never persisted. */
public final class PhoneSecurity {
    private static final int ITERATIONS = 210_000;
    private static final int KEY_BITS = 256;

    private PhoneSecurity() {}

    public static String hashPassword(String password, byte[] salt)
            throws java.security.GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS);
        try {
            byte[] derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            return java.util.Base64.getEncoder().encodeToString(derived);
        } finally {
            spec.clearPassword();
        }
    }
}
