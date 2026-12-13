package net.shasankp000.ChatUtils.Helper;

import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;

import java.io.StringReader;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class JsonUtils {

    public static String cleanJsonString(String jsonString) {
        // Remove ```json and ``` markers
        jsonString = jsonString.replaceAll("```json", "").replaceAll("```", "").trim();

        // Remove only ASCII control characters; non-ASCII text (e.g. Japanese) must be preserved.
        jsonString = jsonString.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]", "");

        // Well-formed JSON is returned untouched so string values are never altered.
        if (isValidJson(jsonString)) {
            return jsonString;
        }

        // Legacy repairs for malformed LLM output.
        String repaired = correctParameterNames(jsonString);
        repaired = repaired.replaceAll("}\\s*]", "}]");

        if (!isValidJson(repaired)) {
            repaired = attemptManualCorrection(repaired);
        }

        // Last resort: the parameter array may simply have been left unclosed.
        if (!isValidJson(repaired) && !repaired.endsWith("}]") && repaired.contains("\"parameterName\"")) {
            String closed = repaired + "}]";
            if (isValidJson(closed)) {
                return closed;
            }
        }

        return repaired;
    }

    private static String correctParameterNames(String jsonString) {
        // Fix parameter names in a malformed JSON string
        jsonString = jsonString.replaceAll("\"name\":", "\"parameterName\":");
        jsonString = jsonString.replaceAll("\"value\":", "\"parameterValue\":");

        // Fix other potential issues
        Pattern pattern = Pattern.compile("\"parameterName\\d+\":\"([a-zA-Z]+)\",\\s*\"parameterValue\":\"([^\"]+)\"");
        StringBuffer sb = getStringBuffer(jsonString, pattern);

        return sb.toString();
    }

    private static StringBuffer getStringBuffer(String jsonString, Pattern pattern) {
        Matcher matcher = pattern.matcher(jsonString);
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            matcher.appendReplacement(sb, Matcher.quoteReplacement("\"parameterName\":\"" + matcher.group(1) + "\",\"parameterValue\":\"" + matcher.group(2) + "\""));
        }
        matcher.appendTail(sb);
        return sb;
    }

    private static boolean isValidJson(String jsonString) {
        try {
            JsonReader reader = new JsonReader(new StringReader(jsonString));
            reader.setStrictness(Strictness.LENIENT);
            com.google.gson.JsonElement element = JsonParser.parseReader(reader);
            return element.isJsonObject() || element.isJsonArray();
        } catch (com.google.gson.JsonParseException | IllegalStateException e) {
            return false;
        }
    }

    private static String attemptManualCorrection(String jsonString) {
        // Attempt to manually correct known issues with the JSON string
        jsonString = jsonString.replaceAll("\"parameterName\\d+\":", "\"parameterName\":");
        jsonString = jsonString.replaceAll("\"parameterValue([a-zA-Z]+)\":", "\"parameterValue\":");

        // Fix trailing commas and other common mistakes
        jsonString = jsonString.replaceAll(",\\s*}", "}");
        jsonString = jsonString.replaceAll(",\\s*]", "]");

        return jsonString;
    }

}
