package net.shasankp000.Overlay;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ThinkingStateManager {
    private static volatile boolean active = false;
    private static final CopyOnWriteArrayList<String> reasoningLines = new CopyOnWriteArrayList<>();
    private static volatile String botName = "";
    private static volatile boolean collapsed = true;

    public static void start(String name) {
        reasoningLines.clear();
        botName = name != null ? name : "";
        collapsed = true;
        active = true;
    }

    public static void appendThoughtLine(String line) {
        if (line != null) {
            reasoningLines.add(line.trim());
        }
    }

    public static void end() {
        active = false;
    }

    public static boolean isThinking() {
        return active;
    }

    public static List<String> getReasoningLines() {
        return reasoningLines;
    }

    public static String getBotName() {
        return botName;
    }

    public static boolean isCollapsed() {
        return collapsed;
    }

    public static void toggleCollapsed() {
        collapsed = !collapsed;
    }
}

