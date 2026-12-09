package dev.aether.engine;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AetherPlayerDrawPlanTest {
    @Test
    void repacksPlayersBySkinAndBuildsOneContiguousDrawPerSkin() {
        String[] skins = {"skin-a", "skin-b", "skin-a", "skin-c"};
        AetherGroupIndex<String> groups = new AetherGroupIndex<>(4);
        groups.build(skins, 4);
        AetherPlayerBatchPlan batches = new AetherPlayerBatchPlan(4);
        batches.build(groups, new int[4], 4);

        float[] source = new float[180];
        float[] destination = new float[180];
        for (int i = 0; i < source.length; i++) source[i] = i + 1;
        int[] offsets = {0, 60, 90, 120};
        int[] floats = {60, 30, 30, 60};
        int[] vertices = {6, 3, 3, 6};

        int used = AetherPlayerGeometryReorder.reorder(
                source, destination, source.length, offsets, floats, 4, batches);

        assertEquals(180, used);
        assertEquals(0, offsets[0]);
        assertEquals(90, offsets[1]);
        assertEquals(60, offsets[2]);
        assertEquals(120, offsets[3]);
        assertArrayEquals(slice(source, 0, 60), slice(destination, 0, 60));
        assertArrayEquals(slice(source, 90, 30), slice(destination, 60, 30));
        assertArrayEquals(slice(source, 60, 30), slice(destination, 90, 30));
        assertArrayEquals(slice(source, 120, 60), slice(destination, 120, 60));

        AetherPlayerGeometryDrawPlan plan = new AetherPlayerGeometryDrawPlan(4);
        plan.build(batches, offsets, floats, vertices, 4);
        assertEquals(3, plan.packetCount());
        assertEquals(3, plan.batchCount());
        assertEquals(0, plan.missingGeometryCount());
        assertEquals(0, plan.rejectedRangeCount());

        assertEquals(0, plan.batchFirstVertex(0));
        assertEquals(9, plan.batchVertexCount(0));
        assertEquals(2, plan.batchSize(0));
        assertEquals(9, plan.batchFirstVertex(1));
        assertEquals(3, plan.batchVertexCount(1));
        assertEquals(12, plan.batchFirstVertex(2));
        assertEquals(6, plan.batchVertexCount(2));
    }

    @Test
    void skipsMissingGeometryAndRejectsInvalidRanges() {
        String[] skins = {"skin-a", "skin-b", "skin-c"};
        AetherGroupIndex<String> groups = new AetherGroupIndex<>(3);
        groups.build(skins, 3);
        AetherPlayerBatchPlan batches = new AetherPlayerBatchPlan(3);
        batches.build(groups, new int[3], 3);

        AetherPlayerGeometryDrawPlan plan = new AetherPlayerGeometryDrawPlan(3);
        plan.build(batches, new int[]{0, -1, 60}, new int[]{60, 0, 25}, new int[]{6, 0, 3}, 3);
        assertEquals(1, plan.batchCount());
        assertEquals(1, plan.missingGeometryCount());
        assertEquals(1, plan.rejectedRangeCount());
    }

    @Test
    void rejectsMismatchedPlayerCounts() {
        AetherGroupIndex<String> groups = new AetherGroupIndex<>(2);
        groups.build(new String[]{"skin-a"}, 1);
        AetherPlayerBatchPlan batches = new AetherPlayerBatchPlan(2);
        batches.build(groups, new int[2], 1);
        AetherPlayerGeometryDrawPlan plan = new AetherPlayerGeometryDrawPlan(2);
        assertThrows(IllegalArgumentException.class,
                () -> plan.build(batches, new int[2], new int[2], new int[2], 2));
    }

    @Test
    void clearsPreviousBatchesAndCountersWhenRebuiltWithNoPlayers() {
        AetherGroupIndex<String> groups = new AetherGroupIndex<>(2);
        groups.build(new String[]{"skin-a", "skin-b"}, 2);
        AetherPlayerBatchPlan batches = new AetherPlayerBatchPlan(2);
        batches.build(groups, new int[2], 2);
        AetherPlayerGeometryDrawPlan plan = new AetherPlayerGeometryDrawPlan(2);
        plan.build(batches, new int[]{0, -1}, new int[]{60, 0}, new int[]{6, 0}, 2);
        assertEquals(1, plan.batchCount());
        assertEquals(1, plan.missingGeometryCount());

        groups.clear();
        batches.build(groups, new int[2], 0);
        plan.build(batches, new int[0], new int[0], new int[0], 0);
        assertEquals(0, plan.packetCount());
        assertEquals(0, plan.batchCount());
        assertEquals(0, plan.missingGeometryCount());
        assertEquals(0, plan.rejectedRangeCount());
    }

    private static float[] slice(float[] source, int offset, int length) {
        return java.util.Arrays.copyOfRange(source, offset, offset + length);
    }
}
