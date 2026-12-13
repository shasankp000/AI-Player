package net.shasankp000.ChatUtils;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ChatContextManager {
    private static final Map<UUID, ClarificationState> pendingClarifications = new ConcurrentHashMap<>();

    public static void setPendingClarification(UUID playerUUID, String originalMessage, String clarifyingQuestion, String botName) {
        if (playerUUID == null) return;
        pendingClarifications.put(playerUUID, new ClarificationState(originalMessage, clarifyingQuestion, botName));
    }

    public static ClarificationState getPendingClarification(UUID playerUUID) {
        if (playerUUID == null) return null;
        return pendingClarifications.get(playerUUID);
    }

    public static void clearPendingClarification(UUID playerUUID) {
        if (playerUUID == null) return;
        pendingClarifications.remove(playerUUID);
    }

    public static boolean isAwaitingClarification(UUID playerUUID) {
        if (playerUUID == null) return false;
        return pendingClarifications.containsKey(playerUUID);
    }
}

