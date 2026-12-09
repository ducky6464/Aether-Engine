package dev.aether.engine;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

/** Runtime bridge between vanilla frustum checks and the adaptive visibility policy. */
public final class AetherEntityVisibility {
    private static final AetherVisibilityController CONTROLLER = new AetherVisibilityController();

    private AetherEntityVisibility() { }

    public static void beginFrame(int currentFps) {
        CONTROLLER.beginFrame(currentFps);
    }

    public static void setEnabled(boolean enabled) {
        CONTROLLER.setEnabled(enabled);
    }

    public static boolean isEnabled() {
        return CONTROLLER.isEnabled();
    }

    /** Called only after vanilla's frustum check has already accepted the entity. */
    public static boolean shouldCull(Entity entity, double cameraX, double cameraY, double cameraZ) {
        if (entity == null || !CONTROLLER.isEnabled()) return false;
        MinecraftClient client = MinecraftClient.getInstance();
        if (entity == client.player || entity == client.getCameraEntity()
                || entity == client.targetedEntity || client.hasOutline(entity)) return false;

        double dx = entity.getX() - cameraX;
        double dy = entity.getY() - cameraY;
        double dz = entity.getZ() - cameraZ;
        double distanceSquared = dx * dx + dy * dy + dz * dz;
        return CONTROLLER.shouldCull(entity instanceof PlayerEntity, distanceSquared);
    }

    public static String report() {
        return CONTROLLER.report();
    }
}
