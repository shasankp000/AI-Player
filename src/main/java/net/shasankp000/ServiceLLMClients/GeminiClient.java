package net.shasankp000.ServiceLLMClients;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;

public class GeminiClient implements LLMClient {
    public static final String DEFAULT_MODEL = "gemini-2.5-flash";

    private final String apiKey;
    private final String modelName;
    private final HttpClient client;
    public static final Logger LOGGER = LoggerFactory.getLogger("Gemini-Client");

    public GeminiClient(String apiKey, String modelName) {
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.modelName = normalizeModelName(modelName);
        this.client = net.shasankp000.ServiceLLMClients.SharedHttpClient.get();
    }

    static String normalizeModelName(String rawModelName) {
        if (rawModelName == null) {
            return DEFAULT_MODEL;
        }
        String trimmed = rawModelName.trim();
        if (trimmed.isEmpty() || trimmed.contains(" ") || trimmed.equalsIgnoreCase("null")) {
            return DEFAULT_MODEL;
        }
        if (trimmed.startsWith("models/")) {
            trimmed = trimmed.substring("models/".length());
        }
        return trimmed.isEmpty() ? DEFAULT_MODEL : trimmed;
    }

    static JsonObject buildRequestBody(String systemPrompt, String userPrompt) {
        JsonObject requestBody = new JsonObject();

        if (systemPrompt != null && !systemPrompt.isBlank()) {
            JsonObject systemInstruction = new JsonObject();
            JsonArray sysParts = new JsonArray();
            JsonObject sysText = new JsonObject();
            sysText.addProperty("text", systemPrompt);
            sysParts.add(sysText);
            systemInstruction.add("parts", sysParts);
            requestBody.add("systemInstruction", systemInstruction);
        }

        JsonArray contents = new JsonArray();
        JsonObject userPart = new JsonObject();
        userPart.addProperty("role", "user");

        JsonArray partsArray = new JsonArray();
        JsonObject userTextPart = new JsonObject();
        userTextPart.addProperty("text", userPrompt != null ? userPrompt : "");
        partsArray.add(userTextPart);

        userPart.add("parts", partsArray);
        contents.add(userPart);
        requestBody.add("contents", contents);

        return requestBody;
    }

    static String extractResponseText(String responseBody) {
        JsonObject jsonResponse = JsonParser.parseString(responseBody).getAsJsonObject();
        JsonArray candidates = jsonResponse.has("candidates") && jsonResponse.get("candidates").isJsonArray()
                ? jsonResponse.getAsJsonArray("candidates") : null;
        if (candidates == null || candidates.isEmpty()) {
            return "Error: Gemini returned no candidates (possibly blocked by safety filters).";
        }
        JsonObject firstCandidate = candidates.get(0).getAsJsonObject();
        JsonObject content = firstCandidate.has("content") && firstCandidate.get("content").isJsonObject()
                ? firstCandidate.getAsJsonObject("content") : null;
        JsonArray parts = content != null && content.has("parts") && content.get("parts").isJsonArray()
                ? content.getAsJsonArray("parts") : null;
        if (parts == null || parts.isEmpty()) {
            return "Error: Gemini returned an empty response.";
        }
        // Skip "thought" parts emitted by reasoning models (e.g., gemini-2.5-flash/pro) and join text parts.
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            JsonObject part = parts.get(i).getAsJsonObject();
            boolean thought = part.has("thought") && part.get("thought").getAsBoolean();
            if (!thought && part.has("text") && !part.get("text").isJsonNull()) {
                text.append(part.get("text").getAsString());
            }
        }
        return text.toString();
    }

    @Override
    public String sendPrompt(String systemPrompt, String userPrompt) {
        try {
            JsonObject requestBody = buildRequestBody(systemPrompt, userPrompt);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/" + modelName + ":generateContent"))
                    .timeout(java.time.Duration.ofSeconds(90))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .POST(BodyPublishers.ofString(requestBody.toString()))
                    .build();

            HttpResponse<String> response = client.send(request, BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                return "Error: " + response.statusCode() + " - " + response.body();
            }

            return extractResponseText(response.body());

        } catch (Exception e) {
            LOGGER.error("Error in Gemini Client: {}", e.getMessage());
            return "Error: " + e.getMessage();
        }
    }

    /**
     * Checks if the Gemini API is reachable and the key is valid by making a
     * quick, lightweight request to the models endpoint.
     *
     * @return true if the API returns a 200 status code, false otherwise.
     */
    @Override
    public boolean isReachable() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models"))
                    .timeout(java.time.Duration.ofSeconds(15))
                    .header("x-goog-api-key", apiKey)
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, BodyHandlers.ofString());
            return response.statusCode() == 200;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public String getProvider() {
        return "Google Gemini";
    }
}
