package net.shasankp000.GameAI.handoff;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ItemHandoffHandlerTest {

    @Test
    void reactionsNeverSwapThrowerAndItemNames() {
        String thrower = "AlexPlayer";
        String item = "Diamond Sword";

        for (ItemTier tier : ItemTier.values()) {
            for (int i = 0; i < 40; i++) {
                String msg = ItemHandoffHandler.pickReaction(tier, false, thrower, item);
                assertTrue(msg.contains(thrower), "Missing thrower in: " + msg);
                assertTrue(msg.contains(item), "Missing item in: " + msg);
                assertFalse(msg.contains("From " + item), "Reversed thrower/item in: " + msg);
                assertFalse(msg.contains("from " + item), "Reversed thrower/item in: " + msg);
                assertFalse(msg.contains("A " + thrower), "Reversed thrower/item in: " + msg);
                assertFalse(msg.contains("a " + thrower), "Reversed thrower/item in: " + msg);
            }
        }
        for (int i = 0; i < 20; i++) {
            String msg = ItemHandoffHandler.pickReaction(ItemTier.COMMON, true, thrower, "Cobblestone");
            assertTrue(msg.contains(thrower));
            assertTrue(msg.contains("Cobblestone"));
        }
    }
}
