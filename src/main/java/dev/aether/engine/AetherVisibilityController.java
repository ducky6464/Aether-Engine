package dev.aether.engine;

/**
 * Low-allocation adaptive distance policy for remote entity rendering.
 * It never changes entity simulation or server state. The caller must preserve
 * the local player and camera entity before asking this policy to cull.
 */
public final class AetherVisibilityController {
    private static final int ESCALATE_HOLD_FRAMES = 5;
    private static final int RELAX_HOLD_FRAMES = 20;
    // Level zero preserves vanilla's configured visibility distance.
    private static final double[] PLAYER_DISTANCE = {Double.POSITIVE_INFINITY, 80.0, 64.0, 48.0};
    private static final double[] ENTITY_DISTANCE = {Double.POSITIVE_INFINITY, 48.0, 32.0, 24.0};

    private boolean enabled;
    private int level;
    private int pendingLevel = -1;
    private int pendingFrames;
    private int currentFps;
    private int candidates;
    private int culled;
    private int previousCandidates;
    private int previousCulled;

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        pendingLevel = -1;
        pendingFrames = 0;
        if (!enabled) {
            level = 0;
            candidates = culled = previousCandidates = previousCulled = 0;
        }
    }

    public void beginFrame(int fps) {
        currentFps = Math.max(0, fps);
        previousCandidates = candidates;
        previousCulled = culled;
        candidates = 0;
        culled = 0;
        if (!enabled) return;

        int desired = desiredLevel(currentFps, previousCandidates);
        if (desired == level) {
            pendingLevel = -1;
            pendingFrames = 0;
            return;
        }
        if (pendingLevel != desired) {
            pendingLevel = desired;
            pendingFrames = 1;
        } else {
            pendingFrames++;
        }
        int required = desired > level ? ESCALATE_HOLD_FRAMES : RELAX_HOLD_FRAMES;
        if (pendingFrames >= required) {
            level = desired;
            pendingLevel = -1;
            pendingFrames = 0;
        }
    }

    private static int desiredLevel(int fps, int candidates) {
        if ((fps > 0 && fps < 30) || candidates >= 160) return 3;
        if ((fps > 0 && fps < 42) || candidates >= 120) return 2;
        if ((fps > 0 && fps < 55) || candidates >= 80) return 1;
        return 0;
    }

    public boolean shouldCull(boolean player, double distanceSquared) {
        if (!enabled || !Double.isFinite(distanceSquared) || distanceSquared < 0.0) return false;
        candidates++;
        double distance = player ? PLAYER_DISTANCE[level] : ENTITY_DISTANCE[level];
        boolean result = distanceSquared > distance * distance;
        if (result) culled++;
        return result;
    }

    public boolean isEnabled() { return enabled; }
    public int level() { return level; }
    public int currentFps() { return currentFps; }
    public int candidatesThisFrame() { return candidates; }
    public int culledThisFrame() { return culled; }
    public int previousCandidates() { return previousCandidates; }
    public int previousCulled() { return previousCulled; }
    public double playerDistance() { return PLAYER_DISTANCE[level]; }
    public double entityDistance() { return ENTITY_DISTANCE[level]; }

    public String report() {
        String playerRange = level == 0 ? "vanilla" : String.format(java.util.Locale.ROOT, "%.0f", playerDistance());
        String entityRange = level == 0 ? "vanilla" : String.format(java.util.Locale.ROOT, "%.0f", entityDistance());
        return String.format(java.util.Locale.ROOT,
                "Aether visibility | enabled=%s | level=%d/3 | FPS=%d | playerRange=%s | entityRange=%s | candidates=%d | culled=%d | previousCandidates=%d | previousCulled=%d",
                enabled, level, currentFps, playerRange, entityRange,
                candidates, culled, previousCandidates, previousCulled);
    }
}
