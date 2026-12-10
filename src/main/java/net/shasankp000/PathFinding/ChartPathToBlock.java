package net.shasankp000.PathFinding;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.shasankp000.Entity.LookController;
import net.shasankp000.PlayerUtils.FoodConsumptionTool;
import net.shasankp000.PlayerUtils.blockDetectionUnit;

import java.util.Objects;

public class ChartPathToBlock {

    public static String chart(ServerPlayer bot, BlockPos targetBlockPos, String blockType) {
        CommandSourceStack botSource = bot.createCommandSourceStack().withSuppressedOutput().withMaximumPermission(net.minecraft.server.permissions.PermissionSet.ALL_PERMISSIONS);
        MinecraftServer server = bot.createCommandSourceStack().getServer();
        if (server == null) {
            return "Server unavailable for path charting.";
        }
        String botName = bot.getName().getString();

        // Never block the server main thread with while(true) + Thread.sleep (causes a full server deadlock).
        if (server.isSameThread()) {
            LookController.faceBlock(bot, targetBlockPos);
            NavigationService.navigate(bot, targetBlockPos, NavigationOptions.of(false));
            return "Started non-blocking navigation toward " + targetBlockPos.toShortString() + ".";
        }

        // Worker-thread path: bounded iterations, with all MC API calls marshalled onto the server thread.
        final int maxSteps = 100; // 5 seconds max
        for (int step = 0; step < maxSteps; step++) {
            FoodConsumptionTool.awaitResume(bot);

            java.util.concurrent.CompletableFuture<String> tickResult = new java.util.concurrent.CompletableFuture<>();
            server.execute(() -> {
                try {
                    LookController.faceBlock(bot, targetBlockPos);
                    server.getCommands().performPrefixedCommand(botSource, "/player " + botName + " move forward");

                    Vec3 nextPos = bot.position().add(bot.getViewVector(1.0f).scale(0.1));
                    if (bot.level().getBlockState(BlockPos.containing(nextPos)).canOcclude()) {
                        server.getCommands().performPrefixedCommand(botSource, "/player " + botName + " stop");
                        BlockPos hitPos = blockDetectionUnit.detectBlocks(bot, blockType);
                        if (hitPos != null && hitPos.equals(targetBlockPos)) {
                            tickResult.complete("Bot is now in front of the target block! Bot is at "
                                    + bot.blockPosition().getX() + " " + bot.blockPosition().getY() + " " + bot.blockPosition().getZ());
                        } else {
                            tickResult.complete("Hit obstacle that is not target block! Need to adjust.");
                        }
                        return;
                    }
                    tickResult.complete(null);
                } catch (Exception e) {
                    tickResult.complete("Path charting error: " + e.getMessage());
                }
            });

            try {
                String outcome = tickResult.get(2, java.util.concurrent.TimeUnit.SECONDS);
                if (outcome != null) {
                    return outcome;
                }
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                server.execute(() -> server.getCommands().performPrefixedCommand(botSource, "/player " + botName + " stop"));
                return "Path charting interrupted.";
            } catch (Exception e) {
                server.execute(() -> server.getCommands().performPrefixedCommand(botSource, "/player " + botName + " stop"));
                return "Path charting timed out.";
            }
        }

        server.execute(() -> server.getCommands().performPrefixedCommand(botSource, "/player " + botName + " stop"));
        return "Timed out approaching target block at " + targetBlockPos.toShortString() + ".";
    }

}
