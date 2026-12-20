package net.shasankp000.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.shasankp000.Entity.createFakePlayer;
import net.shasankp000.GraphicalUserInterface.ConfigManager;

@SuppressWarnings("UnstableApiUsage")
public class BotGameplayTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksDownload();
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                server.getPlayerList().op(player.nameAndId());
                server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "configMan");
            });
            context.waitForScreen(ConfigManager.class);
            context.waitTicks(2);
            context.runOnClient(client -> client.gui.setScreen(null));

            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "bot spawn SmokeBot training");
            });
            world.getServer().waitFor(server -> server.getPlayerList().getPlayerByName("SmokeBot") != null);

            Vec3 start = world.getServer().computeOnServer(server -> {
                ServerPlayer bot = server.getPlayerList().getPlayerByName("SmokeBot");
                if (!(bot instanceof createFakePlayer) || !bot.isAlive()) {
                    throw new AssertionError("Training command did not spawn a live fake player");
                }
                return bot.position();
            });

            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "bot teleport_forward SmokeBot");
            });
            world.getServer().runOnServer(server -> {
                ServerPlayer bot = server.getPlayerList().getPlayerByName("SmokeBot");
                if (bot == null || bot.position().x <= start.x) {
                    throw new AssertionError("Bot movement command did not move the fake player");
                }
            });

            Vec3 beforeWalk = world.getServer().computeOnServer(server -> server.getPlayerList().getPlayerByName("SmokeBot").position());
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "bot walk SmokeBot 1");
            });
            world.getServer().waitFor(server -> {
                ServerPlayer bot = server.getPlayerList().getPlayerByName("SmokeBot");
                if (bot == null) {
                    return false;
                }
                double dx = bot.getX() - beforeWalk.x;
                double dz = bot.getZ() - beforeWalk.z;
                return dx * dx + dz * dz > 0.04;
            });
        }
    }
}
