package dev.aether.engine;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AetherVisibilityControllerTest {
    @Test
    void visibilityIsDisabledByDefaultAndDoesNotCull() {
        AetherVisibilityController controller = new AetherVisibilityController();
        assertFalse(controller.isEnabled());
        assertFalse(controller.shouldCull(false, 100_000.0));
        assertEquals(0, controller.candidatesThisFrame());
    }

    @Test
    void healthyPressureKeepsVanillaVisibilityRange() {
        AetherVisibilityController controller = new AetherVisibilityController();
        controller.setEnabled(true);
        controller.beginFrame(60);
        assertEquals(0, controller.level());
        assertFalse(controller.shouldCull(false, 500.0 * 500.0));
        assertFalse(controller.shouldCull(true, 500.0 * 500.0));
        assertEquals(2, controller.candidatesThisFrame());
    }

    @Test
    void preservesLongerRangeForPlayersThanOtherEntities() {
        AetherVisibilityController controller = new AetherVisibilityController();
        controller.setEnabled(true);
        for (int i = 0; i < 5; i++) controller.beginFrame(25);
        assertEquals(3, controller.level());
        assertTrue(controller.shouldCull(false, 40.0 * 40.0));
        assertFalse(controller.shouldCull(true, 40.0 * 40.0));
        assertTrue(controller.shouldCull(true, 60.0 * 60.0));
    }

    @Test
    void escalatesAfterShortHoldAndRelaxesOnlyAfterLongHold() {
        AetherVisibilityController controller = new AetherVisibilityController();
        controller.setEnabled(true);
        for (int i = 0; i < 4; i++) controller.beginFrame(20);
        assertEquals(0, controller.level());
        controller.beginFrame(20);
        assertEquals(3, controller.level());

        for (int i = 0; i < 19; i++) controller.beginFrame(120);
        assertEquals(3, controller.level());
        controller.beginFrame(120);
        assertEquals(0, controller.level());
    }

    @Test
    void reportsCandidateAndCullCountsForPreviousFrame() {
        AetherVisibilityController controller = new AetherVisibilityController();
        controller.setEnabled(true);
        for (int i = 0; i < 5; i++) controller.beginFrame(25);
        controller.shouldCull(false, 100.0 * 100.0);
        controller.shouldCull(true, 10.0 * 10.0);
        assertEquals(2, controller.candidatesThisFrame());
        assertEquals(1, controller.culledThisFrame());
        controller.beginFrame(25);
        assertEquals(2, controller.previousCandidates());
        assertEquals(1, controller.previousCulled());
        assertEquals(0, controller.candidatesThisFrame());
        assertTrue(controller.report().contains("previousCulled=1"));
    }

    @Test
    void disablingRestoresVanillaDistancesAndClearsPressure() {
        AetherVisibilityController controller = new AetherVisibilityController();
        controller.setEnabled(true);
        for (int i = 0; i < 5; i++) controller.beginFrame(20);
        assertEquals(3, controller.level());
        controller.setEnabled(false);
        assertEquals(0, controller.level());
        assertFalse(controller.shouldCull(false, 100_000.0));
    }
}
