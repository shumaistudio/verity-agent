package dev.verityagent;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class AiClient {
    public record Message(String role, String text) {}

    /** An error whose message is safe to show and log: it never contains request or response data. */
    public static final class SafeException extends RuntimeException {
        SafeException(String message) { super(message); }
    }

    private static String key(String raw) {
        String key = raw == null ? "" : raw.trim();
        if (key.startsWith(KeyCipher.PREFIX)) throw new SafeException("Saved API key cannot be read. Please enter it again.");
        // The JDK puts the whole value into its exception if a header has illegal characters
        if (!key.chars().allMatch(c -> c > 32 && c < 127)) throw new SafeException("API key has invalid characters.");
        return key;
    }

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .version(HttpClient.Version.HTTP_1_1) // many local servers have no HTTP/2
            .build();

    public static CompletableFuture<String> ask(VerityConfig c, String system, List<Message> messages) {
        try {
            boolean gemini = c.provider == VerityConfig.Provider.GEMINI;
            HttpRequest request = gemini ? gemini(c, system, messages) : openAi(c, system, messages);
            return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                    .thenApply(response -> {
                        if (response.statusCode() / 100 != 2) {
                            // The body is dropped: it can echo part of the key
                            int status = response.statusCode();
                            String hint = switch (status) {
                                case 400, 401, 403 -> "check the API key and model";
                                case 404 -> "check the model and URL";
                                case 429 -> "rate or usage limit";
                                default -> "server error";
                            };
                            throw new SafeException("HTTP " + status + " (" + hint + ")");
                        }
                        JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                        return gemini ? geminiText(json) : openAiText(json);
                    });
        } catch (RuntimeException e) {
            return CompletableFuture.failedFuture(e instanceof SafeException ? e
                    : new SafeException("Invalid AI settings (" + e.getClass().getSimpleName() + ")"));
        }
    }

    private static HttpRequest.Builder post(String url, JsonObject body) {
        return HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(180))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8));
    }

    private static JsonObject message(String role, String content) {
        JsonObject o = new JsonObject();
        o.addProperty("role", role);
        o.addProperty("content", content);
        return o;
    }

    private static HttpRequest openAi(VerityConfig c, String system, List<Message> messages) {
        boolean custom = c.provider == VerityConfig.Provider.CUSTOM;
        String key = key(custom ? c.customKey : c.openaiKey);
        String url = "https://api.openai.com/v1/chat/completions";
        if (custom) {
            url = c.customUrl.trim().replaceAll("/+$", "");
            if (!url.endsWith("/chat/completions")) url += "/chat/completions";
        } else if (key.isEmpty()) {
            throw new SafeException("OpenAI API key is empty");
        }
        JsonArray array = new JsonArray();
        array.add(message("system", system));
        for (Message m : messages) array.add(message(m.role(), m.text()));
        JsonObject body = new JsonObject();
        body.addProperty("model", (custom ? c.customModel : c.openaiModel).trim());
        body.add("messages", array);
        HttpRequest.Builder builder = post(url, body);
        if (!key.isEmpty()) builder.header("Authorization", "Bearer " + key);
        return builder.build();
    }

    private static JsonObject parts(String text) {
        JsonObject part = new JsonObject();
        part.addProperty("text", text);
        JsonArray parts = new JsonArray();
        parts.add(part);
        JsonObject content = new JsonObject();
        content.add("parts", parts);
        return content;
    }

    private static HttpRequest gemini(VerityConfig c, String system, List<Message> messages) {
        String key = key(c.geminiKey);
        if (key.isEmpty()) throw new SafeException("Gemini API key is empty");
        JsonArray contents = new JsonArray();
        for (Message m : messages) {
            JsonObject content = parts(m.text());
            content.addProperty("role", m.role().equals("assistant") ? "model" : "user");
            contents.add(content);
        }
        JsonObject body = new JsonObject();
        body.add("system_instruction", parts(system));
        body.add("contents", contents);
        String model = c.geminiModel.trim().replaceFirst("^models/", "");
        return post("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent", body)
                .header("x-goog-api-key", key)
                .build();
    }

    private static String openAiText(JsonObject json) {
        return json.getAsJsonArray("choices").get(0).getAsJsonObject()
                .getAsJsonObject("message").get("content").getAsString();
    }

    private static String geminiText(JsonObject json) {
        StringBuilder out = new StringBuilder();
        JsonObject content = json.getAsJsonArray("candidates").get(0).getAsJsonObject().getAsJsonObject("content");
        for (JsonElement e : content.getAsJsonArray("parts")) {
            JsonObject part = e.getAsJsonObject();
            if (part.has("text") && !part.has("thought")) out.append(part.get("text").getAsString());
        }
        return out.toString();
    }
}
