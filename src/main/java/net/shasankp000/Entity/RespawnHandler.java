package net.shasankp000.Entity;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.server.level.ServerPlayer;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Tracks spawned bot names and dispatches a single {@link ServerPlayerEvents#AFTER_RESPAWN}
 * listener instead of registering a new permanent Fabric listener on every bot spawn.
 */
public class RespawnHandler {
    private static final Set<String> trackedBotNames = ConcurrentHashMap.newKeySet();
    private static final AtomicBoolean listenerRegistered = new AtomicBoolean(false);

    public static void registerRespawnListener(ServerPlayer bot) {
        if (bot == null) return;
        trackedBotNames.add(bot.getName().getString());

        if (listenerRegistered.compareAndSet(false, true)) {
            ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
                if (newPlayer != null && trackedBotNames.contains(newPlayer.getName().getString())) {
                    System.out.println("Detected bot respawn for " + newPlayer.getName().getString());
                    AutoFaceEntity.handleBotRespawn(newPlayer);
                }
            });
        }
    }

    public static void unregisterBot(String botName) {
        if (botName != null) {
            trackedBotNames.remove(botName);
        }
    }

    public static void clearAll() {
        trackedBotNames.clear();
    }
}

