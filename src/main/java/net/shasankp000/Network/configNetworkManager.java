package net.shasankp000.Network;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.permission.v1.PermissionContext;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.shasankp000.AIPlayer;
import net.shasankp000.ChatUtils.ChatUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Predicate;


public class configNetworkManager {

    public static final Logger LOGGER = LoggerFactory.getLogger("ConfigNetworkMan");
    public static final Predicate<CommandSourceStack> BOT_COMMAND_PERMISSION = PermissionPredicates.custom(
            context -> {
                CommandSourceStack source = context.get(PermissionContext.COMMAND_SOURCE_STACK);
                return source != null && canUseBotCommands(source);
            }, false);
    public static final Predicate<CommandSourceStack> CONFIG_COMMAND_PERMISSION = PermissionPredicates.custom(
            context -> {
                CommandSourceStack source = context.get(PermissionContext.COMMAND_SOURCE_STACK);
                return source != null && canManageServerConfig(source.getPlayer());
            }, false);

    /**
     * Returns whether the player may view and update the server's AI configuration.
     * The server's operator list is authoritative; client-side state is never trusted.
     */
    public static boolean canManageServerConfig(ServerPlayer player) {
        if (player == null) {
            return false;
        }

        MinecraftServer server = player.level().getServer();
        return server != null && server.getPlayerList().isOp(player.nameAndId());
    }

    /**
     * Returns whether the command source may use the privileged {@code /bot} and debug commands.
     * Console / command-block sources are trusted; players must be server operators.
     */
    public static boolean canUseBotCommands(CommandSourceStack source) {
        if (source == null) {
            return false;
        }
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return source.getEntity() == null;
        }
        return canManageServerConfig(player);
    }

    private static boolean rejectUnauthorizedConfigChange(ServerPlayer player, String packetType) {
        if (canManageServerConfig(player)) {
            return false;
        }

        LOGGER.warn("Rejected unauthorized {} configuration packet from {} ({})",
                packetType, player.getName().getString(), player.getUUID());
        player.sendSystemMessage(Component.literal("You do not have permission to change the server AI configuration."));
        return true;
    }

    // Called on the server side: sends a packet to the specified player.
    public static void sendOpenConfigPacket(ServerPlayer player) {
        String configData = ConfigJsonUtil.configToJson();
        OpenConfigPayload payload = new OpenConfigPayload(configData); // initialize the config data onto the payload
        ServerPlayNetworking.send(player, payload);
    }


    // Client-side packet senders live in ClientConfigNetworkManager so dedicated servers never load ClientPlayNetworking.


    // On the server side: register a receiver for the model name save config packet.
    @SuppressWarnings("resource")
    public static void registerServerModelNameSaveReceiver(MinecraftServer server) {
        ServerPlayNetworking.registerGlobalReceiver(SaveConfigPayload.ID, (payload, context) -> {
            String newConfigData = payload.configData();
            ServerPlayer sender = context.player();

            // Run the config update on the server thread
            context.server().execute(() -> {
                if (rejectUnauthorizedConfigChange(sender, "model-selection")) {
                    return;
                }

                AIPlayer.CONFIG.setSelectedLanguageModel(newConfigData);
                AIPlayer.CONFIG.save();
                CommandSourceStack serverCommandSource = server.createCommandSourceStack().withSuppressedOutput().withMaximumPermission(net.minecraft.server.permissions.PermissionSet.ALL_PERMISSIONS);
                ChatUtils.sendSystemMessage(serverCommandSource, "Config saved to server successfully!");
            });
        });
    }

    // On the server side: register a single receiver for all API key save packets.
    public static void registerServerAPIKeySaveReceiver(MinecraftServer server) {
        ServerPlayNetworking.registerGlobalReceiver(SaveAPIKeyPayload.ID, (payload, context) -> {
            String provider = payload.provider();
            String newKey = payload.key();
            ServerPlayer sender = context.player();

            // Run the config update on the server thread
            context.server().execute(() -> {
                if (rejectUnauthorizedConfigChange(sender, "API-key")) {
                    return;
                }

                switch (provider) {
                    case "openai":
                    case "gpt":
                        AIPlayer.CONFIG.setOpenAIKey(newKey);
                        break;
                    case "gemini":
                    case "google":
                        AIPlayer.CONFIG.setGeminiKey(newKey);
                        break;
                    case "claude":
                    case "anthropic":
                        AIPlayer.CONFIG.setClaudeKey(newKey);
                        break;
                    case "grok":
                    case "xai":
                    case "xAI":
                        AIPlayer.CONFIG.setGrokKey(newKey);
                        break;
                    case "custom":
                        AIPlayer.CONFIG.setCustomApiKey(newKey);
                        break;
                    case "ollama":
                        LOGGER.error("Error! Ollama is not supported in this mode!");
                        return;
                    default:
                        LOGGER.error("Error! Unsupported provider!");
                        return;
                }
                AIPlayer.CONFIG.save();
                net.shasankp000.FilingSystem.EmbeddingClientFactory.clearCache();
                CommandSourceStack serverCommandSource = server.createCommandSourceStack().withSuppressedOutput().withMaximumPermission(net.minecraft.server.permissions.PermissionSet.ALL_PERMISSIONS);
                ChatUtils.sendSystemMessage(serverCommandSource, "API Key for " + provider + " saved successfully!");
            });
        });
    }

    // On the server side: register a receiver for custom provider settings.
    public static void registerServerCustomProviderSaveReceiver(MinecraftServer server) {
        ServerPlayNetworking.registerGlobalReceiver(SaveCustomProviderPayload.ID, (payload, context) -> {
            String newApiKey = payload.apiKey();
            String newApiUrl = payload.apiUrl();
            ServerPlayer sender = context.player();

            // Run the config update on the server thread
            context.server().execute(() -> {
                if (rejectUnauthorizedConfigChange(sender, "custom-provider")) {
                    return;
                }

                String urlProblem = CustomUrlValidator.validate(newApiUrl);
                if (urlProblem != null) {
                    LOGGER.warn("Rejected custom API URL from {}: {}", sender.getName().getString(), urlProblem);
                    sender.sendSystemMessage(Component.literal("Custom API URL rejected: " + urlProblem));
                    return;
                }

                AIPlayer.CONFIG.setCustomApiKey(newApiKey);
                AIPlayer.CONFIG.setCustomApiUrl(newApiUrl);
                AIPlayer.CONFIG.save();
                net.shasankp000.FilingSystem.EmbeddingClientFactory.clearCache();
                CommandSourceStack serverCommandSource = server.createCommandSourceStack().withSuppressedOutput().withMaximumPermission(net.minecraft.server.permissions.PermissionSet.ALL_PERMISSIONS);
                ChatUtils.sendSystemMessage(serverCommandSource, "Custom provider settings saved successfully!");
            });
        });
    }

    // On the server side: handle chat messages directed at a bot from any connected client.
    public static void registerServerBotChatReceiver(MinecraftServer server) {
        ServerPlayNetworking.registerGlobalReceiver(BotChatPayload.ID, (payload, context) -> {
            ServerPlayer sender = context.player();
            String botName = payload.botName();
            String message = payload.message();
            if (botName == null || botName.isBlank() || message == null || message.isBlank()) {
                return;
            }

            context.server().execute(() -> {
                String llmProvider = System.getProperty("aiplayer.llmMode", "custom");
                java.util.UUID playerUUID = sender.getUUID();

                switch (llmProvider) {
                    case "openai", "gpt", "google", "gemini", "anthropic", "claude", "xAI", "xai", "grok", "custom" -> {
                        net.shasankp000.ServiceLLMClients.LLMClient llmClient =
                                net.shasankp000.FilingSystem.LLMClientFactory.createClient(llmProvider);
                        if (llmClient != null) {
                            net.shasankp000.ServiceLLMClients.LLMServiceHandler.runFromChat(message, botName, playerUUID, llmClient);
                        } else {
                            LOGGER.error("LLM client is null for provider: {}", llmProvider);
                            sender.sendSystemMessage(Component.literal("AI-Player: LLM client is not configured for provider '" + llmProvider + "'."));
                        }
                    }
                    case "player2" -> {
                        net.shasankp000.ServiceLLMClients.LLMClient llmClient =
                                net.shasankp000.FilingSystem.LLMClientFactory.createClient(
                                        "player2",
                                        playerUUID,
                                        msg -> ChatUtils.sendSystemMessage(sender.createCommandSourceStack(), msg)
                                );
                        if (llmClient != null) {
                            net.shasankp000.ServiceLLMClients.LLMServiceHandler.runFromChat(message, botName, playerUUID, llmClient);
                        } else {
                            LOGGER.error("Player2 client creation failed for {}", sender.getName().getString());
                        }
                    }
                    case "ollama" -> {
                        net.shasankp000.OllamaClient.ollamaClient.runFromChat(message, botName, playerUUID);
                    }
                    default -> {
                        LOGGER.warn("Unsupported LLM provider on server: {}", llmProvider);
                        sender.sendSystemMessage(Component.literal("AI-Player: Unsupported LLM provider '" + llmProvider + "'."));
                    }
                }
            });
        });
    }


}
