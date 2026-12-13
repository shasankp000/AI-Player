package net.shasankp000.Overlay;

import net.shasankp000.ChatUtils.ChatContextManager;
import net.shasankp000.Database.VectorExtensionHelper;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ThreadSafetyAndSqliteTest {

    @Test
    void thinkingStateManagerHandlesNullAndSnapshots() {
        ThinkingStateManager.start("Steve");
        ThinkingStateManager.appendThoughtLine("  step 1 ");
        ThinkingStateManager.appendThoughtLine(null);
        assertTrue(ThinkingStateManager.isThinking());
        assertEquals("Steve", ThinkingStateManager.getBotName());
        assertEquals(1, ThinkingStateManager.getReasoningLines().size());
        assertEquals("step 1", ThinkingStateManager.getReasoningLines().get(0));
        ThinkingStateManager.end();
        assertFalse(ThinkingStateManager.isThinking());
    }

    @Test
    void chatContextManagerHandlesNullAndLifecycle() {
        assertFalse(ChatContextManager.isAwaitingClarification(null));
        assertNull(ChatContextManager.getPendingClarification(null));
        UUID uid = UUID.randomUUID();
        ChatContextManager.setPendingClarification(uid, "orig", "q?", "Steve");
        assertTrue(ChatContextManager.isAwaitingClarification(uid));
        ChatContextManager.clearPendingClarification(uid);
        assertFalse(ChatContextManager.isAwaitingClarification(uid));
    }

    @Test
    void cosineDistanceHandlesNullAndEmptyVectorsWithoutThrowing() throws Exception {
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            VectorExtensionHelper.registerCosineDistanceIfNeeded(conn);
            try (PreparedStatement ps = conn.prepareStatement("SELECT cosine_distance(NULL, '[1,0]'), cosine_distance('[]', '[1,0]')");
                 ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals(1.0, rs.getDouble(1), 1e-6);
                assertEquals(1.0, rs.getDouble(2), 1e-6);
            }
        }
    }
}
