package net.shasankp000.ServiceLLMClients;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;

public class OpenAIModelFetcher implements ModelFetcher {

    private final HttpClient client;

    public OpenAIModelFetcher() {
        this.client = net.shasankp000.ServiceLLMClients.SharedHttpClient.get();
    }

    @Override
    public List<String> fetchModels(String apiKey) {
        List<String> modelList = new ArrayList<>();
        if (apiKey == null || apiKey.trim().isEmpty()) {
            return modelList; // Return empty list if no API key is provided
        }

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.openai.com/v1/models"))
                    .timeout(SharedHttpClient.SHORT_REQUEST_TIMEOUT)
                    .header("Authorization", "Bearer " + apiKey)
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                JsonObject jsonResponse = JsonParser.parseString(response.body()).getAsJsonObject();
                JsonArray models = jsonResponse.getAsJsonArray("data");

                for (JsonElement modelElement : models) {
                    JsonObject modelObject = modelElement.getAsJsonObject();
                    String modelId = modelObject.get("id").getAsString();

                    // Include chat & reasoning models (gpt-*, o1*, o3*, o4*, chatgpt-*), exclude non-chat endpoints
                    String lower = modelId.toLowerCase();
                    boolean isChatFamily = lower.startsWith("gpt-") || lower.startsWith("o1")
                            || lower.startsWith("o3") || lower.startsWith("o4") || lower.startsWith("chatgpt-");
                    boolean isNonChat = lower.contains("embed") || lower.contains("audio") || lower.contains("tts")
                            || lower.contains("whisper") || lower.contains("dall-e") || lower.contains("moderation")
                            || lower.contains("realtime") || lower.contains("transcribe");
                    if (isChatFamily && !isNonChat) {
                        modelList.add(modelId);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            // Handle exceptions (e.g., network error, invalid key)
        }

        return modelList;
    }
}
