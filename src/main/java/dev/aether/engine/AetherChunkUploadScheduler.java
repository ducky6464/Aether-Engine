package dev.aether.engine;

/**
 * Optional frame-budget gate for repeated chunk upload drains.
 * It never changes chunk generation or mesh contents. When enabled, it may
 * defer extra upload drains in an already-over-budget frame; every third
 * deferred opportunity is serviced to prevent starvation.
 */
public final class AetherChunkUploadScheduler {
    private static final long LOW_FPS_BUDGET_NANOS = 8_000_000L;
    private static final long VERY_LOW_FPS_BUDGET_NANOS = 4_000_000L;
    private static final int MAX_CONSECUTIVE_DEFERS = 2;

    private static boolean enabled;
    private static long frameStartNanos;
    private static int frameFps;
    private static int uploadCallsThisFrame;
    private static int deferredThisFrame;
    private static int lastFrameUploadCalls;
    private static int lastFrameDeferred;
    private static int consecutiveDefers;
    private static long totalDeferred;
    private static long totalServicedAfterDefers;

    private AetherChunkUploadScheduler() { }

    public static synchronized void setEnabled(boolean value) {
        enabled = value;
        consecutiveDefers = 0;
    }

    public static synchronized void beginFrame(int fps) {
        lastFrameUploadCalls = uploadCallsThisFrame;
        lastFrameDeferred = deferredThisFrame;
        uploadCallsThisFrame = 0;
        deferredThisFrame = 0;
        frameFps = Math.max(0, fps);
        frameStartNanos = System.nanoTime();
    }

    /** Returns true only when the caller should cancel this upload drain. */
    public static synchronized boolean shouldDeferUpload() {
        uploadCallsThisFrame++;
        if (!enabled || frameStartNanos == 0L || uploadCallsThisFrame <= 1) return false;

        long elapsed = System.nanoTime() - frameStartNanos;
        long budget = frameFps > 0 && frameFps < 30
                ? VERY_LOW_FPS_BUDGET_NANOS : LOW_FPS_BUDGET_NANOS;
        boolean overloaded = frameFps > 0 && frameFps < 50 && elapsed >= budget;
        if (!overloaded) {
            consecutiveDefers = 0;
            return false;
        }
        if (consecutiveDefers >= MAX_CONSECUTIVE_DEFERS) {
            consecutiveDefers = 0;
            totalServicedAfterDefers++;
            return false;
        }
        consecutiveDefers++;
        deferredThisFrame++;
        totalDeferred++;
        return true;
    }

    public static synchronized String report() {
        return String.format(java.util.Locale.ROOT,
                "Aether chunk scheduler | enabled=%s | FPS=%d | uploadCallsLastFrame=%d | deferredLastFrame=%d | totalDeferred=%d | forcedServiceAfterDefers=%d | policy=first upload always allowed; at most 2 consecutive deferrals",
                enabled, frameFps, lastFrameUploadCalls, lastFrameDeferred,
                totalDeferred, totalServicedAfterDefers);
    }

    public static synchronized boolean isEnabled() { return enabled; }
    public static synchronized long totalDeferred() { return totalDeferred; }
    public static synchronized long totalServicedAfterDefers() { return totalServicedAfterDefers; }
}
