package dev.aether.engine;

/**
 * Re-packs per-player vertex ranges into contiguous material batches.
 * All storage is caller-owned and preallocated; this method performs no allocations.
 */
public final class AetherPlayerGeometryReorder {
    private AetherPlayerGeometryReorder() { }

    public static int reorder(float[] source, float[] destination, int usedFloats,
                              int[] offsets, int[] floatCounts, int playerCount,
                              AetherPlayerBatchPlan batches) {
        if (source == null || destination == null || offsets == null || floatCounts == null || batches == null) {
            throw new NullPointerException("geometry reorder input");
        }
        if (usedFloats < 0 || usedFloats > source.length || usedFloats > destination.length
                || playerCount < 0 || playerCount > offsets.length || playerCount > floatCounts.length
                || batches.playerCount() != playerCount) {
            throw new IllegalArgumentException("geometry reorder input exceeds its capacity");
        }
        int output = 0;
        for (int batch = 0; batch < batches.batchCount(); batch++) {
            for (int item = 0; item < batches.batchSize(batch); item++) {
                int player = batches.playerIndex(batch, item);
                int start = offsets[player];
                int count = floatCounts[player];
                if (start < 0 || count <= 0) continue;
                if (start % AetherPlayerVertexWriter.SOURCE_FLOATS_PER_VERTEX != 0
                        || count % AetherPlayerVertexWriter.SOURCE_FLOATS_PER_VERTEX != 0
                        || start > usedFloats - count || output > destination.length - count) {
                    throw new IllegalArgumentException("invalid player geometry range for player " + player);
                }
                System.arraycopy(source, start, destination, output, count);
                offsets[player] = output;
                output += count;
            }
        }
        return output;
    }
}
