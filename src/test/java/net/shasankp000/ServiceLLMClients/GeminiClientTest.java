package net.shasankp000.ServiceLLMClients;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GeminiClientTest {

    @Test
    void normalizesModelNameAndFallsBackToDefault() {
        assertEquals(GeminiClient.DEFAULT_MODEL, GeminiClient.normalizeModelName(null));
        assertEquals(GeminiClient.DEFAULT_MODEL, GeminiClient.normalizeModelName(""));
        assertEquals(GeminiClient.DEFAULT_MODEL, GeminiClient.normalizeModelName("No models available. Please enter an API key"));
        assertEquals("gemini-2.5-pro", GeminiClient.normalizeModelName("models/gemini-2.5-pro"));
        assertEquals("gemini-2.5-flash", GeminiClient.normalizeModelName(" gemini-2.5-flash "));
    }

    @Test
    void buildsSystemInstructionSeparatelyFromUserContents() {
        JsonObject body = GeminiClient.buildRequestBody("You are Steve.", "Hello!");
        assertTrue(body.has("systemInstruction"));
        assertEquals("You are Steve.",
                body.getAsJsonObject("systemInstruction")
                        .getAsJsonArray("parts").get(0).getAsJsonObject()
                        .get("text").getAsString());
        assertEquals("Hello!",
                body.getAsJsonArray("contents").get(0).getAsJsonObject()
                        .getAsJsonArray("parts").get(0).getAsJsonObject()
                        .get("text").getAsString());
    }

    @Test
    void extractsTextWhileSkippingThoughtParts() {
        String json = """
                {
                  "candidates": [{
                    "content": {
                      "parts": [
                        {"text": "internal reasoning", "thought": true},
                        {"text": "Hello from Gemini!"}
                      ]
                    }
                  }]
                }
                """;
        assertEquals("Hello from Gemini!", GeminiClient.extractResponseText(json));
    }

    @Test
    void handlesEmptyCandidatesGracefully() {
        String json = "{\"candidates\": []}";
        assertTrue(GeminiClient.extractResponseText(json).startsWith("Error:"));
    }

    @Test
    void embeddingDefaultsUseGeminiEmbedding001With768Dimensions() {
        assertEquals("gemini-embedding-001", GeminiEmbeddingClient.DEFAULT_MODEL);
        assertEquals(768, GeminiEmbeddingClient.OUTPUT_DIMENSIONALITY);
    }
}
