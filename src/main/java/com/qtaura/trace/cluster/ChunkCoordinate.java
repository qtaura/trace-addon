package com.qtaura.trace.cluster;

public record ChunkCoordinate(int x, int z) {
    public int chebyshevDistance(ChunkCoordinate other) {
        return Math.max(Math.abs(x - other.x), Math.abs(z - other.z));
    }
}
