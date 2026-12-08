package net.shasankp000.WebSearch;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import net.shasankp000.AIPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;

public class AISearchConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger("ai-search-config");
    public static String GEMINI_API_KEY = "";
    public static String SERPER_API_KEY = "";
    public static String PREFERRED_PROVIDER = "gemini";

    static {
        if (!AIPlayer.CONFIG.getGeminiKey().isEmpty()) {
            GEMINI_API_KEY = AIPlayer.CONFIG.getGeminiKey(); // using the same api key for web search purposes as well.
        }

        loadConfig();
    }

    private static void loadConfig() {
        try {
            Path configPath = Paths.get("config", "ai_search_config.json");
            if (!Files.exists(configPath)) {
                setupIfMissing();
                return; // No need to load after creation
            }
            String json = Files.readString(configPath);
            ObjectMapper mapper = new ObjectMapper();
            JsonNode node = mapper.readTree(json);
            String fileGeminiKey = node.path("gemini_api_key").asText("").trim();
            if (!fileGeminiKey.isEmpty() && !fileGeminiKey.equals("YOUR_GEMINI_API_KEY_HERE")) {
                GEMINI_API_KEY = fileGeminiKey;
            }
            String fileSerperKey = node.path("serper_api_key").asText("").trim();
            SERPER_API_KEY = fileSerperKey.equals("YOUR_SERPER_API_KEY_HERE") ? "" : fileSerperKey;
            PREFERRED_PROVIDER = node.path("preferred_provider").asText("gemini");
        } catch (IOException e) {
            LOGGER.error("❌ Failed to load AI Search config: {}", e.getMessage());
        }
    }

    public static void setupIfMissing() {
        try {
            Path configDir = Paths.get("config");
            Path configPath = configDir.resolve("ai_search_config.json");

            if (!Files.exists(configDir)) {
                Files.createDirectories(configDir);
            }

            if (!Files.exists(configPath)) {
                ObjectMapper mapper = new ObjectMapper();
                ObjectNode root = mapper.createObjectNode();
                root.put("gemini_api_key", "YOUR_GEMINI_API_KEY_HERE");
                root.put("serper_api_key", "YOUR_SERPER_API_KEY_HERE");
                root.put("preferred_provider", "gemini");

                Files.writeString(
                        configPath,
                        mapper.writerWithDefaultPrettyPrinter().writeValueAsString(root),
                        StandardCharsets.UTF_8
                );
                LOGGER.info("✅ Created default ai_search_config.json in config folder.");
            } else {
                LOGGER.info("ℹ️ ai_search_config.json already exists, no setup needed.");
            }
        } catch (IOException e) {
            LOGGER.error("❌ Failed to create AI Search config: {}", e.getMessage());
        }
    }
}
