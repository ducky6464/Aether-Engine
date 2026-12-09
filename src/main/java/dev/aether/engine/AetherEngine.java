package dev.aether.engine;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.util.math.MatrixStack;

/**
 * Public entry point for Aether's Minecraft-specialized rendering API.
 * Minecraft remains authoritative until a compatible custom draw pipeline is
 * available; the instance upload ring is groundwork, not a renderer.
 */
public final class AetherEngine {
    private static volatile AetherBackend backend;
    private static volatile boolean initialized;
    private static volatile boolean initializationAttempted;
    private static volatile String initializationError = "";
    private static final AetherInstanceBatch INSTANCE_BATCH = new AetherInstanceBatch();
    private static final AetherPlayerRenderQueue PLAYER_RENDER_QUEUE = new AetherPlayerRenderQueue();
    private static final AetherPlayerGeometryDrawPlan PLAYER_GEOMETRY_DRAW_PLAN = new AetherPlayerGeometryDrawPlan(PLAYER_RENDER_QUEUE.capacity());
    private static final AetherPlayerGeometryArena PLAYER_GEOMETRY_ARENA =
            new AetherPlayerGeometryArena(128, 128, 128 * 128 * 60);
    private static final AetherInstanceBufferPool INSTANCE_BUFFER_POOL = new AetherInstanceBufferPool();
    private static final AetherPlayerGeometryBufferPool PLAYER_GEOMETRY_BUFFER_POOL =
            new AetherPlayerGeometryBufferPool(PLAYER_GEOMETRY_ARENA.capacityFloats());
    private static volatile GpuBuffer lastUploadedPlayerGeometryBuffer;
    private static boolean playerGeometryPrepared;
    private static volatile GpuBuffer lastUploadedInstanceBuffer;
    private static volatile boolean uploadSelfTestRequested;
    private static long uploadSelfTestRuns;
    private static long uploadSelfTestPassed;
    private static long uploadSelfTestFailed;
    private static volatile String uploadSelfTestStatus = "not run";

    private AetherEngine() { }

    public static void beginFrame() {
        INSTANCE_BATCH.beginFrame();
        PLAYER_RENDER_QUEUE.beginFrame();
        PLAYER_GEOMETRY_ARENA.beginFrame();
        playerGeometryPrepared = false;
        // This reference is valid only for the frame whose upload completed.
        // Never expose a previous frame's ring slot after it may be recycled.
        lastUploadedInstanceBuffer = null;
        lastUploadedPlayerGeometryBuffer = null;
        if (!initialized && !initializationAttempted) initialize();
        AetherBackend active = backend;
        if (active != null) active.beginFrame();
    }

    public static void endFrame() {
        // Player grouping and draw-plan generation are only useful to the opt-in
        // mirror/replacement path. Do not spend CPU time on them in normal play.
        if (AetherPlayerWorldRenderer.shouldCapturePlayerSnapshots()) {
            buildPlayerGeometryDrawPlan();
        }
        if (INSTANCE_BATCH.instanceCount() > 0) {
            lastUploadedInstanceBuffer = INSTANCE_BUFFER_POOL.upload(INSTANCE_BATCH);
        }
        if (uploadSelfTestRequested) {
            uploadSelfTestRequested = false;
            uploadSelfTestRuns++;
            AetherInstanceBatch testBatch = new AetherInstanceBatch(1);
            float[] identity = new float[16];
            identity[0] = identity[5] = identity[10] = identity[15] = 1.0f;
            if (testBatch.tryAppend(identity, 0xFFFFFFFF, 0)) {
                GpuBuffer uploaded = INSTANCE_BUFFER_POOL.upload(testBatch);
                if (uploaded != null) {
                    uploadSelfTestPassed++;
                    uploadSelfTestStatus = "passed: 72-byte GPU upload queued and fenced (no draw issued)";
                    lastUploadedInstanceBuffer = uploaded;
                } else {
                    uploadSelfTestFailed++;
                    uploadSelfTestStatus = "failed: upload returned no buffer; inspect ring errors/skips";
                }
            } else {
                uploadSelfTestFailed++;
                uploadSelfTestStatus = "failed: could not stage the test instance";
            }
        }
        AetherBackend active = backend;
        if (active != null) active.endFrame();
    }

    /** Builds CPU-side skin groups and draw packets once per frame without touching the GPU. */
    private static void buildPlayerGeometryDrawPlan() {
        if (playerGeometryPrepared) return;
        PLAYER_RENDER_QUEUE.buildSkinGroups();
        // Repack equal-skin player geometry so each compatible group is one contiguous draw.
        PLAYER_GEOMETRY_ARENA.reorderForDraw(PLAYER_RENDER_QUEUE.batchPlan(), PLAYER_RENDER_QUEUE.size());
        PLAYER_GEOMETRY_DRAW_PLAN.build(
                PLAYER_RENDER_QUEUE.batchPlan(),
                PLAYER_GEOMETRY_ARENA.offsets(),
                PLAYER_GEOMETRY_ARENA.floatCounts(),
                PLAYER_GEOMETRY_ARENA.vertexCounts(),
                PLAYER_RENDER_QUEUE.size());
        playerGeometryPrepared = true;
    }

    /**
     * Uploads this frame's captured geometry only when the opt-in player path
     * requests a custom draw. Normal vanilla gameplay does not build or upload
     * custom player geometry.
     */
    public static GpuBuffer preparePlayerGeometryForDraw() {
        AetherRenderThread.assertCurrent();
        buildPlayerGeometryDrawPlan();
        if (lastUploadedPlayerGeometryBuffer == null && PLAYER_GEOMETRY_ARENA.usedFloats() > 0) {
            lastUploadedPlayerGeometryBuffer = PLAYER_GEOMETRY_BUFFER_POOL.upload(PLAYER_GEOMETRY_ARENA);
        }
        return lastUploadedPlayerGeometryBuffer;
    }

    /** Places a GPU fence after the render pass that consumed this frame's geometry. */
    public static boolean markPlayerGeometryDrawSubmitted(GpuBuffer buffer) {
        return PLAYER_GEOMETRY_BUFFER_POOL.markDrawSubmitted(buffer);
    }

    public static void initialize() {
        if (initialized || initializationAttempted || !RenderSystem.isOnRenderThread()) return;
        // Capability detection is a one-time startup operation. If the active
        // context cannot be queried, keep the vanilla backend and avoid
        // retrying/logging on every frame.
        initializationAttempted = true;
        try {
            AetherCapabilities capabilities = AetherCapabilities.detect();
            backend = new VanillaBackend(capabilities);
            initialized = true;
            AetherEngineClient.LOGGER.info(
                    "Aether initialized: backend={}, OpenGL {}.{}, instancedArrays={}, SSBO={}",
                    backend.name(), capabilities.majorVersion(), capabilities.minorVersion(),
                    capabilities.instancedArrays(), capabilities.shaderStorageBuffers());
        } catch (RuntimeException exception) {
            initializationError = exception.getClass().getSimpleName() + ": " + exception.getMessage();
            AetherEngineClient.LOGGER.warn("Aether capability detection failed; vanilla rendering remains active.",
                    exception);
        }
    }

    public static void close() {
        if (!RenderSystem.isOnRenderThread()) {
            AetherEngineClient.LOGGER.warn("Aether GPU resources were not closed because shutdown was not on the render thread.");
            return;
        }
        INSTANCE_BUFFER_POOL.close();
        PLAYER_GEOMETRY_BUFFER_POOL.close();
        lastUploadedInstanceBuffer = null;
    }

    public static boolean isInitialized() { return initialized; }
    public static AetherBackend backend() { return backend; }
    public static AetherInstanceBatch instanceBatch() { return INSTANCE_BATCH; }
    public static AetherPlayerRenderQueue playerRenderQueue() { return PLAYER_RENDER_QUEUE; }
    public static AetherPlayerGeometryArena playerGeometryArena() { return PLAYER_GEOMETRY_ARENA; }
    public static AetherPlayerGeometryDrawPlan playerGeometryDrawPlan() { return PLAYER_GEOMETRY_DRAW_PLAN; }
    /** Captures the posed base model using the renderer's current entity transform. */
    public static boolean capturePlayerGeometry(int playerIndex, ModelPart root, MatrixStack matrices, int packedLight) {
        if (!RenderSystem.isOnRenderThread() || root == null || matrices == null) return false;
        return PLAYER_GEOMETRY_ARENA.captureOnRenderThread(playerIndex, root, matrices, packedLight);
    }
    public static AetherInstanceBufferPool instanceBufferPool() { return INSTANCE_BUFFER_POOL; }
    public static AetherPlayerGeometryBufferPool playerGeometryBufferPool() { return PLAYER_GEOMETRY_BUFFER_POOL; }
    public static GpuBuffer lastUploadedPlayerGeometryBuffer() { return lastUploadedPlayerGeometryBuffer; }
    public static GpuBuffer lastUploadedInstanceBuffer() { return lastUploadedInstanceBuffer; }
    /** Queues a one-record upload smoke test for the next render-thread frame end. */
    public static boolean requestUploadSelfTest() {
        if (uploadSelfTestRequested) return false;
        uploadSelfTestRequested = true;
        return true;
    }
    public static String uploadSelfTestStatus() { return uploadSelfTestStatus; }
    public static long uploadSelfTestRuns() { return uploadSelfTestRuns; }
    public static long uploadSelfTestPassed() { return uploadSelfTestPassed; }
    public static long uploadSelfTestFailed() { return uploadSelfTestFailed; }
    public static String initializationError() { return initializationError; }
}
