package dev.verityagent;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/**
 * Keeps API keys from being readable in the config file. The secret lives in the user's home folder,
 * so sharing the config folder alone does not reveal them. It does not protect against other programs on this PC.
 */
final class KeyCipher {
    static final String PREFIX = "enc:v1:";

    private static SecretKeySpec secret() throws IOException {
        Path file = Path.of(System.getProperty("user.home"), ".verity_agent", "secret.key");
        if (!Files.exists(file)) {
            byte[] bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
            Files.createDirectories(file.getParent());
            try {
                Files.write(Files.createFile(file), bytes);
            } catch (FileAlreadyExistsException ignored) {
                // created by another instance: use that one
            }
        }
        return new SecretKeySpec(Files.readAllBytes(file), "AES");
    }

    static String encrypt(String plain) throws IOException, GeneralSecurityException {
        if (plain == null || plain.isEmpty() || plain.startsWith(PREFIX)) return plain;
        byte[] iv = new byte[12];
        new SecureRandom().nextBytes(iv);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, secret(), new GCMParameterSpec(128, iv));
        byte[] data = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
        byte[] out = Arrays.copyOf(iv, iv.length + data.length);
        System.arraycopy(data, 0, out, iv.length, data.length);
        return PREFIX + Base64.getEncoder().encodeToString(out);
    }

    /** Returns the value unchanged if it cannot be decrypted, so that it is never lost. */
    static String decrypt(String stored) {
        if (stored == null) return "";
        if (!stored.startsWith(PREFIX)) return stored;
        try {
            byte[] in = Base64.getDecoder().decode(stored.substring(PREFIX.length()));
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, secret(), new GCMParameterSpec(128, in, 0, 12));
            return new String(cipher.doFinal(in, 12, in.length - 12), StandardCharsets.UTF_8);
        } catch (IOException | GeneralSecurityException | RuntimeException e) {
            return stored;
        }
    }
}
