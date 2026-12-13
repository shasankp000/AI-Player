package net.shasankp000.Network;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Client-side packet senders separated from {@link configNetworkManager} so dedicated servers
 * never load {@link ClientPlayNetworking}.
 */
@Environment(EnvType.CLIENT)
public final class ClientConfigNetworkManager {

    private ClientConfigNetworkManager() {
    }

    public static void sendSaveConfigPacket(String configData) {
        ClientPlayNetworking.send(new SaveConfigPayload(configData));
    }

    public static void sendSaveAPIPacket(String provider, String key) {
        ClientPlayNetworking.send(new SaveAPIKeyPayload(provider, key));
    }

    public static void sendSaveCustomProviderPacket(String apiKey, String apiUrl) {
        ClientPlayNetworking.send(new SaveCustomProviderPayload(apiKey, apiUrl));
    }

    public static void sendBotChatPacket(String botName, String message) {
        ClientPlayNetworking.send(new BotChatPayload(botName, message));
    }
}
