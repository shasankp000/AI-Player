package net.shasankp000.PlayerUtils;

import net.minecraft.world.phys.Vec3;
import net.shasankp000.Entity.AutoFaceEntity;
import net.shasankp000.PathFinding.MovementType;
import net.shasankp000.PathFinding.NavigationController;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CombatMathTest {

    @Test
    void bowMatchingExcludesBowlAndCrossbow() {
        assertTrue(CombatStrategyUtils.isBowItem("minecraft:bow", "Bow"));
        assertFalse(CombatStrategyUtils.isBowItem("minecraft:bowl", "Bowl"));
        assertFalse(CombatStrategyUtils.isBowItem("minecraft:crossbow", "Crossbow"));
        assertTrue(CombatStrategyUtils.isCrossbowItem("minecraft:crossbow", "Crossbow"));
    }

    @Test
    void axeMatchingExcludesPickaxe() {
        assertTrue(CombatStrategyUtils.isMeleeAxeItem("minecraft:diamond_axe", "Diamond Axe"));
        assertFalse(CombatStrategyUtils.isMeleeAxeItem("minecraft:diamond_pickaxe", "Diamond Pickaxe"));
        assertFalse(CombatStrategyUtils.isMeleeAxeItem("minecraft:iron_pickaxe", "Iron Pickaxe"));
    }

    @Test
    void distanceBetweenIsRelativeToBotNotOrigin() {
        assertEquals(5.0, CombatStrategyUtils.distanceBetween(103.0, 64.0, 204.0, 100.0, 64.0, 200.0), 1e-6);
    }

    @Test
    void outOfRangeBallisticPitchAimsUpwardNegativeInMinecraft() {
        // 200 blocks away is well beyond arrow range -> discriminant < 0 -> must aim UP (negative pitch)
        float pitch = RangedWeaponUtils.calculateBallisticPitch(200.0, 0.0, 3.0, 0.05, 0.01);
        assertTrue(pitch < 0.0f, "Out-of-range pitch must be negative (aiming upward), got: " + pitch);
        assertEquals(-42.0f, pitch, 1e-4f);
    }

    @Test
    void relativeAngleMatchesMinecraftYawConvention() {
        // Bot at (0,0) facing South (yaw = 0 -> +Z):
        // Target at (0, +10) is directly in front -> ~0°
        assertEquals(0.0, AutoFaceEntity.computeRelativeAngle(0, 0, 0f, 0, 10), 1e-6);
        // Target at (-10, 0) is to the right (West, yaw 90) -> 90°
        assertEquals(90.0, AutoFaceEntity.computeRelativeAngle(0, 0, 0f, -10, 0), 1e-6);
        // Target at (0, -10) is behind (North, yaw 180) -> 180°
        assertEquals(180.0, AutoFaceEntity.computeRelativeAngle(0, 0, 0f, 0, -10), 1e-6);
        // Target at (+10, 0) is to the left (East, yaw 270) -> 270°
        assertEquals(270.0, AutoFaceEntity.computeRelativeAngle(0, 0, 0f, 10, 0), 1e-6);
    }

    @Test
    void navigationControllerJumpsContinuouslyWhenExitingWaterUpward() {
        NavigationController.Observation obs = new NavigationController.Observation(
                new Vec3(0.5, 64.2, 0.5), Vec3.ZERO, false, true, false, 300, 20);
        NavigationController.WaypointState wp = new NavigationController.WaypointState(
                new Vec3(1.5, 65.0, 0.5), MovementType.EXIT_WATER, false, true, true);
        NavigationController.Command cmd = NavigationController.decide(obs, wp);
        assertEquals(NavigationController.JumpCommand.CONTINUOUS, cmd.jump());
    }
}
