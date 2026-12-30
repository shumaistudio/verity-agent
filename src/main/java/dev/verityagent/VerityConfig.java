package dev.verityagent;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;

public class VerityConfig {
    public enum Provider { OPENAI, GEMINI, CUSTOM }

    public Provider provider = Provider.OPENAI;
    public String openaiKey = "";
    public String openaiModel = "gpt-6-luna";
    public String geminiKey = "";
    public String geminiModel = "gemini-3.8-flash";
    public String customUrl = "http://localhost:11434/v1";
    public String customModel = "";
    public String customKey = "";

    private static final Logger LOG = LoggerFactory.getLogger("verity_agent");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile VerityConfig instance = new VerityConfig();

    public static VerityConfig get() { return instance; }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("verity_agent.json");
    }

    private static boolean isPlain(String key) {
        return key != null && !key.isEmpty() && !key.startsWith(KeyCipher.PREFIX);
    }

    public static void load() {
        try {
            if (!Files.exists(path())) {
                save(instance);
                return;
            }
            VerityConfig c = GSON.fromJson(Files.readString(path(), StandardCharsets.UTF_8), VerityConfig.class);
            if (c != null) {
                if (c.provider == null) c.provider = Provider.OPENAI;
                // Keys saved in plain text by earlier builds get encrypted right away
                boolean plain = isPlain(c.openaiKey) || isPlain(c.geminiKey) || isPlain(c.customKey);
                c.openaiKey = KeyCipher.decrypt(c.openaiKey);
                c.geminiKey = KeyCipher.decrypt(c.geminiKey);
                c.customKey = KeyCipher.decrypt(c.customKey);
                instance = c;
                if (plain) save(c);
            }
        } catch (IOException | RuntimeException e) {
            LOG.warn("Could not load verity_agent.json: {}", e.getClass().getSimpleName());
        }
    }

    public static void save(VerityConfig config) {
        instance = config;
        try {
            VerityConfig stored = config.copy();
            stored.openaiKey = KeyCipher.encrypt(stored.openaiKey);
            stored.geminiKey = KeyCipher.encrypt(stored.geminiKey);
            stored.customKey = KeyCipher.encrypt(stored.customKey);
            Files.writeString(path(), GSON.toJson(stored), StandardCharsets.UTF_8);
        } catch (IOException | GeneralSecurityException | RuntimeException e) {
            // Never log the exception itself, and never fall back to writing plain text
            LOG.warn("Could not save verity_agent.json: {}", e.getClass().getSimpleName());
        }
    }

    public VerityConfig copy() {
        return GSON.fromJson(GSON.toJson(this), VerityConfig.class);
    }
}
