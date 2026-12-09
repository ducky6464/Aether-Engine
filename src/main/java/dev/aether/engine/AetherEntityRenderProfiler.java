package dev.aether.engine;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.Arrays;

/** Opt-in CPU timings for entity render-state extraction and render-command enqueue. */
public final class AetherEntityRenderProfiler {
    private static final int CAPACITY = 300;
    private static final long[] EXTRACTION = new long[CAPACITY];
    private static final long[] RENDER_ENQUEUE = new long[CAPACITY];
    private static final ThreadLocal<long[]> STARTS = ThreadLocal.withInitial(() -> new long[2]);

    private static volatile boolean enabled;
    private static int extractionCursor, extractionCount;
    private static int enqueueCursor, enqueueCount;
    private static long extractionCalls, playerExtractionCalls, enqueueCalls;

    private AetherEntityRenderProfiler() { }

    public static synchronized void start() {
        Arrays.fill(EXTRACTION, 0L);
        Arrays.fill(RENDER_ENQUEUE, 0L);
        extractionCursor = extractionCount = enqueueCursor = enqueueCount = 0;
        extractionCalls = playerExtractionCalls = enqueueCalls = 0L;
        STARTS.remove();
        enabled = true;
    }

    public static synchronized void stop() {
        enabled = false;
        STARTS.remove();
    }

    public static boolean isEnabled() { return enabled; }

    public static void beginExtraction(Entity entity) {
        if (!enabled) return;
        long[] starts = STARTS.get();
        starts[0] = System.nanoTime();
        extractionCalls++;
        if (entity instanceof PlayerEntity) playerExtractionCalls++;
    }

    public static void endExtraction() {
        if (!enabled) return;
        long[] starts = STARTS.get();
        long start = starts[0];
        starts[0] = 0L;
        if (start != 0L) recordExtractionSample(System.nanoTime() - start);
    }

    public static void beginRenderEnqueue() {
        if (!enabled) return;
        STARTS.get()[1] = System.nanoTime();
        enqueueCalls++;
    }

    public static void endRenderEnqueue() {
        if (!enabled) return;
        long[] starts = STARTS.get();
        long start = starts[1];
        starts[1] = 0L;
        if (start != 0L) recordEnqueueSample(System.nanoTime() - start);
    }

    static synchronized void recordExtractionSample(long elapsedNanos) {
        if (!enabled || elapsedNanos <= 0L) return;
        EXTRACTION[extractionCursor] = elapsedNanos;
        extractionCursor = (extractionCursor + 1) % CAPACITY;
        if (extractionCount < CAPACITY) extractionCount++;
    }

    static synchronized void recordEnqueueSample(long elapsedNanos) {
        if (!enabled || elapsedNanos <= 0L) return;
        RENDER_ENQUEUE[enqueueCursor] = elapsedNanos;
        enqueueCursor = (enqueueCursor + 1) % CAPACITY;
        if (enqueueCount < CAPACITY) enqueueCount++;
    }

    public static synchronized String report() {
        if (extractionCount == 0 && enqueueCount == 0) {
            return enabled
                    ? "Aether entity profiler: collecting samples; wait a few seconds and report again."
                    : "Aether entity profiler: no samples. Run /aether entities profile start first.";
        }
        return "Aether entity CPU profile | extraction=" + summarize(EXTRACTION, extractionCount)
                + " | render-enqueue=" + summarize(RENDER_ENQUEUE, enqueueCount)
                + " | extractionCalls=" + extractionCalls
                + " | playerExtractions=" + playerExtractionCalls
                + " | enqueueCalls=" + enqueueCalls
                + " | GPU execution time not measured";
    }

    private static String summarize(long[] samples, int count) {
        if (count == 0) return "no samples";
        long[] sorted = Arrays.copyOf(samples, count);
        long total = 0L;
        long max = 0L;
        for (long sample : sorted) {
            total += sample;
            max = Math.max(max, sample);
        }
        Arrays.sort(sorted);
        double averageMs = total / (double) count / 1_000_000.0;
        double p95Ms = sorted[Math.max(0, (int) Math.ceil(count * 0.95) - 1)] / 1_000_000.0;
        return String.format(java.util.Locale.ROOT, "%d samples avg=%.3fms p95=%.3fms max=%.3fms",
                count, averageMs, p95Ms, max / 1_000_000.0);
    }
}
