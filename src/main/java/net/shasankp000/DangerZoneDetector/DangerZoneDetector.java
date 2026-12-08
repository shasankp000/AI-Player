package net.shasankp000.DangerZoneDetector;

import net.minecraft.server.level.ServerPlayer;

public class DangerZoneDetector {

    private static final int BOUNDING_BOX_SIZE = 10; // Detection range in blocks

    /**
     * Detects nearby danger zones (lava or cliffs) and calculates the effective danger distance.
     *
     * @param source       The bot entity.
     * @param lavaRange    The range to check for lava blocks.
     * @param cliffRange   The forward range to check for cliffs.
     * @param cliffDepth   The downward range to check for solid blocks (cliff depth).
     * @return The effective danger distance (distance from lava + distance from cliff).
     */
    public static double detectDangerZone(ServerPlayer source, int lavaRange, int cliffRange, int cliffDepth) {
        double lavaDistance = LavaDetector.detectNearestLava(source, lavaRange, BOUNDING_BOX_SIZE);
        double cliffDistance = CliffDetector.detectCliffWithBoundingBox(source, cliffRange, cliffDepth);
        return combineHazardDistances(lavaDistance, cliffDistance);
    }

    /**
     * Combines nearest lava and cliff distances by taking the closest active hazard
     * (instead of summing them, which would misclassify two close hazards as safe).
     * Returns {@code 0.0} when no hazard is detected.
     */
    static double combineHazardDistances(double lavaDistance, double cliffDistance) {
        boolean hasLava = lavaDistance > 0.0 && lavaDistance < Double.MAX_VALUE;
        boolean hasCliff = cliffDistance > 0.0 && cliffDistance < Double.MAX_VALUE;
        if (hasLava && hasCliff) {
            return Math.min(lavaDistance, cliffDistance);
        }
        if (hasLava) {
            return lavaDistance;
        }
        if (hasCliff) {
            return cliffDistance;
        }
        return 0.0;
    }
}

