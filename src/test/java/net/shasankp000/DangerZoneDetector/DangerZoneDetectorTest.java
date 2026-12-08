package net.shasankp000.DangerZoneDetector;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DangerZoneDetectorTest {

    @Test
    void returnsClosestHazardWhenBothPresent() {
        assertEquals(3.0, DangerZoneDetector.combineHazardDistances(3.0, 3.0), 1e-6);
        assertEquals(2.5, DangerZoneDetector.combineHazardDistances(4.0, 2.5), 1e-6);
        assertEquals(1.5, DangerZoneDetector.combineHazardDistances(1.5, 6.0), 1e-6);
    }

    @Test
    void returnsSingleActiveHazardWhenOtherIsMissing() {
        assertEquals(4.0, DangerZoneDetector.combineHazardDistances(4.0, Double.MAX_VALUE), 1e-6);
        assertEquals(4.0, DangerZoneDetector.combineHazardDistances(4.0, 0.0), 1e-6);
        assertEquals(3.5, DangerZoneDetector.combineHazardDistances(Double.MAX_VALUE, 3.5), 1e-6);
        assertEquals(3.5, DangerZoneDetector.combineHazardDistances(0.0, 3.5), 1e-6);
    }

    @Test
    void returnsZeroWhenNoHazardDetected() {
        assertEquals(0.0, DangerZoneDetector.combineHazardDistances(Double.MAX_VALUE, Double.MAX_VALUE), 1e-6);
        assertEquals(0.0, DangerZoneDetector.combineHazardDistances(0.0, 0.0), 1e-6);
    }
}
