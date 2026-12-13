package net.shasankp000.Network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Client -> Server packet sent when a player addresses a bot in chat.
 * Replaces direct client-side access to {@code AIPlayer.serverInstance}, enabling multiplayer support.
 */
public record BotChatPayload(String botName, String message) implements CustomPacketPayload {
    public static final Identifier ID_IDENTIFIER = Identifier.fromNamespaceAndPath("ai-player", "bot_chat");
    public static final CustomPacketPayload.Type<BotChatPayload> ID = new CustomPacketPayload.Type<>(ID_IDENTIFIER);

    private static final StreamCodec<FriendlyByteBuf, String> BOT_NAME_CODEC = new StringCodec(64);
    private static final StreamCodec<FriendlyByteBuf, String> MESSAGE_CODEC = new StringCodec(2048);

    public static final StreamCodec<FriendlyByteBuf, BotChatPayload> CODEC =
            StreamCodec.composite(
                    BOT_NAME_CODEC, BotChatPayload::botName,
                    MESSAGE_CODEC, BotChatPayload::message,
                    BotChatPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
