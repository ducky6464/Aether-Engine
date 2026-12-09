package dev.aether.engine;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AetherEntityRenderProfilerTest {
    @AfterEach
    void stopProfiler() {
        AetherEntityRenderProfiler.stop();
    }

    @Test
    void reportsNoSamplesWhenStopped() {
        AetherEntityRenderProfiler.start();
        AetherEntityRenderProfiler.stop();
        assertTrue(AetherEntityRenderProfiler.report().contains("no samples"));
    }

    @Test
    void reportsExtractionAndEnqueueSamplesSeparately() {
        AetherEntityRenderProfiler.start();
        AetherEntityRenderProfiler.recordExtractionSample(2_000_000L);
        AetherEntityRenderProfiler.recordExtractionSample(4_000_000L);
        AetherEntityRenderProfiler.recordEnqueueSample(1_000_000L);

        String report = AetherEntityRenderProfiler.report();
        assertTrue(report.contains("extraction=2 samples"));
        assertTrue(report.contains("render-enqueue=1 samples"));
        assertTrue(report.contains("avg=3.000ms"));
        assertTrue(report.contains("GPU execution time not measured"));
    }

    @Test
    void restartClearsPreviousSamples() {
        AetherEntityRenderProfiler.start();
        AetherEntityRenderProfiler.recordExtractionSample(5_000_000L);
        AetherEntityRenderProfiler.start();

        assertTrue(AetherEntityRenderProfiler.report().contains("collecting samples"));
    }

    @Test
    void ignoresInvalidDurations() {
        AetherEntityRenderProfiler.start();
        AetherEntityRenderProfiler.recordExtractionSample(0L);
        AetherEntityRenderProfiler.recordEnqueueSample(-1L);
        assertTrue(AetherEntityRenderProfiler.report().contains("collecting samples"));
    }
}
