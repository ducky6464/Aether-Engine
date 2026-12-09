package dev.aether.engine;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AetherChunkUploadSchedulerTest {
    @AfterEach
    void disableScheduler() {
        AetherChunkUploadScheduler.setEnabled(false);
    }

    @Test
    void disabledSchedulerNeverDefers() {
        AetherChunkUploadScheduler.setEnabled(false);
        AetherChunkUploadScheduler.beginFrame(20);
        assertFalse(AetherChunkUploadScheduler.shouldDeferUpload(50_000_000L));
        assertFalse(AetherChunkUploadScheduler.shouldDeferUpload(50_000_000L));
    }

    @Test
    void alwaysAllowsFirstUploadAndDefersOnlyExtraOverBudgetDrains() {
        AetherChunkUploadScheduler.setEnabled(true);
        AetherChunkUploadScheduler.beginFrame(25);
        assertFalse(AetherChunkUploadScheduler.shouldDeferUpload(20_000_000L));
        assertTrue(AetherChunkUploadScheduler.shouldDeferUpload(20_000_000L));
        assertTrue(AetherChunkUploadScheduler.shouldDeferUpload(20_000_000L));
    }

    @Test
    void forcesServiceAfterAtMostTwoConsecutiveDeferrals() {
        AetherChunkUploadScheduler.setEnabled(true);
        AetherChunkUploadScheduler.beginFrame(25);
        AetherChunkUploadScheduler.shouldDeferUpload(20_000_000L);
        assertTrue(AetherChunkUploadScheduler.shouldDeferUpload(20_000_000L));
        assertTrue(AetherChunkUploadScheduler.shouldDeferUpload(20_000_000L));
        assertFalse(AetherChunkUploadScheduler.shouldDeferUpload(20_000_000L));
    }

    @Test
    void doesNotDeferAtHealthyFps() {
        AetherChunkUploadScheduler.setEnabled(true);
        AetherChunkUploadScheduler.beginFrame(60);
        long deferredBefore = AetherChunkUploadScheduler.totalDeferred();
        assertFalse(AetherChunkUploadScheduler.shouldDeferUpload(20_000_000L));
        assertFalse(AetherChunkUploadScheduler.shouldDeferUpload(20_000_000L));
        assertEquals(deferredBefore, AetherChunkUploadScheduler.totalDeferred());
    }
}
