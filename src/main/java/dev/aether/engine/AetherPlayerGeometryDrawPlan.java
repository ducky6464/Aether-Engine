package dev.aether.engine;

import java.util.Arrays;

/** One contiguous draw range per compatible skin/material batch. */
public final class AetherPlayerGeometryDrawPlan {
    public static final int FLOATS_PER_VERTEX = AetherPlayerVertexWriter.SOURCE_FLOATS_PER_VERTEX;

    private final int capacity;
    private final int[] batchSkinGroups, firstVertices, vertexCounts, playerCounts;
    private int batchCount, missingGeometryCount, rejectedRangeCount;

    public AetherPlayerGeometryDrawPlan(int capacity) {
        if (capacity < 1) throw new IllegalArgumentException("capacity must be positive");
        this.capacity = capacity;
        batchSkinGroups = new int[capacity];
        firstVertices = new int[capacity];
        vertexCounts = new int[capacity];
        playerCounts = new int[capacity];
    }

    /**
     * The arena must already have been reordered by skin group. Every batch is
     * validated as one contiguous range before it can be submitted.
     */
    public void build(AetherPlayerBatchPlan source, int[] offsets, int[] floatCounts,
                      int[] perPlayerVertexCounts, int playerCount) {
        if (source == null || offsets == null || floatCounts == null || perPlayerVertexCounts == null) {
            throw new NullPointerException("draw-plan input");
        }
        if (playerCount < 0 || playerCount > capacity || playerCount > offsets.length
                || playerCount > floatCounts.length || playerCount > perPlayerVertexCounts.length
                || source.playerCount() != playerCount) {
            throw new IllegalArgumentException("player count does not match draw-plan capacity and source");
        }
        clear();
        for (int batch = 0; batch < source.batchCount(); batch++) {
            int firstOffset = -1;
            int expectedOffset = -1;
            int totalVertices = 0;
            int validPlayers = 0;
            boolean contiguous = true;

            for (int item = 0; item < source.batchSize(batch); item++) {
                int player = source.playerIndex(batch, item);
                int arenaOffset = offsets[player];
                int floats = floatCounts[player];
                int vertices = perPlayerVertexCounts[player];
                if (arenaOffset < 0 || floats == 0 || vertices == 0) {
                    missingGeometryCount++;
                    continue;
                }
                if (arenaOffset % FLOATS_PER_VERTEX != 0 || floats % FLOATS_PER_VERTEX != 0
                        || vertices != floats / FLOATS_PER_VERTEX) {
                    rejectedRangeCount++;
                    contiguous = false;
                    continue;
                }
                if (firstOffset < 0) {
                    firstOffset = arenaOffset;
                    expectedOffset = arenaOffset;
                }
                if (arenaOffset != expectedOffset) {
                    rejectedRangeCount++;
                    contiguous = false;
                }
                expectedOffset = arenaOffset + floats;
                totalVertices += vertices;
                validPlayers++;
            }

            if (validPlayers > 0 && contiguous && firstOffset >= 0) {
                int outputBatch = batchCount++;
                batchSkinGroups[outputBatch] = source.batchSkinGroup(batch);
                firstVertices[outputBatch] = firstOffset / FLOATS_PER_VERTEX;
                vertexCounts[outputBatch] = totalVertices;
                playerCounts[outputBatch] = validPlayers;
            }
        }
    }

    public void clear() {
        Arrays.fill(playerCounts, 0);
        batchCount = missingGeometryCount = rejectedRangeCount = 0;
    }

    /** Number of draw calls after material batching. */
    public int packetCount() { return batchCount; }
    public int batchCount() { return batchCount; }
    public int missingGeometryCount() { return missingGeometryCount; }
    public int rejectedRangeCount() { return rejectedRangeCount; }
    public int batchSkinGroup(int batch) { checkBatch(batch); return batchSkinGroups[batch]; }
    public int batchSize(int batch) { checkBatch(batch); return playerCounts[batch]; }
    public int batchFirstVertex(int batch) { checkBatch(batch); return firstVertices[batch]; }
    public int batchVertexCount(int batch) { checkBatch(batch); return vertexCounts[batch]; }

    private void checkBatch(int batch) {
        if (batch < 0 || batch >= batchCount) {
            throw new IndexOutOfBoundsException("batch " + batch + " of " + batchCount);
        }
    }
}
