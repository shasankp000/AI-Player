package net.shasankp000.ChatUtils.Helper;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonUtilsTest {

    @Test
    void preservesNonAsciiAndWhitespaceInsideStrings() {
        String input = "{\"message\": \"こんにちは, world: ok\"}";
        String cleaned = JsonUtils.cleanJsonString(input);
        assertEquals("こんにちは, world: ok", JsonParser.parseString(cleaned).getAsJsonObject().get("message").getAsString());
    }

    @Test
    void stripsMarkdownFences() {
        String cleaned = JsonUtils.cleanJsonString("```json\n{\"a\": 1}\n```");
        assertEquals(1, JsonParser.parseString(cleaned).getAsJsonObject().get("a").getAsInt());
    }

    @Test
    void validJsonWithoutParameterNameIsNotModified() {
        String input = "{\"parameterName1\":\"x\",\"ok\":true}";
        assertEquals(input, JsonUtils.cleanJsonString(input));
    }

    @Test
    void repairsTrailingComma() {
        String cleaned = JsonUtils.cleanJsonString("{\"a\": 1,}");
        assertTrue(JsonParser.parseString(cleaned).getAsJsonObject().has("a"));
    }
}
