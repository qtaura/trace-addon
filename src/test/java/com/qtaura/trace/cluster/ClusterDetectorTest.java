package com.qtaura.trace.cluster;

import com.qtaura.trace.scanner.ScoredScanResult;
import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class ClusterDetectorTest {

    private static ScoredScanResult evidence(int rawTotal, double score, String... categories) {
        return new ScoredScanResult(rawTotal, score, 0, Set.of(categories));
    }

    private static ScoredScanResult zeroEvidence() {
        return new ScoredScanResult(0, 0, 0, Set.of());
    }

    @Test
    void zeroEvidenceFilter() {
        ClusterDetector detector = new ClusterDetector();
        detector.configure(2, 25, 100, 500, 1500);

        ChunkCoordinate coord = new ChunkCoordinate(5, 5);
        ProcessResult result = detector.process(coord, "minecraft:overworld", zeroEvidence());

        assertNull(result);
        assertEquals(0, detector.activeClusters().size());
        assertEquals(0, detector.processedChunkCount());

        ProcessResult accepted = detector.process(coord, "minecraft:overworld", evidence(10, 50, "chests"));
        assertNotNull(accepted);
        assertEquals(1, detector.activeClusters().size());
    }

    @Test
    void adjacentChunksMerge() {
        ClusterDetector detector = new ClusterDetector();
        detector.configure(2, 25, 100, 500, 1500);

        ChunkCoordinate a = new ChunkCoordinate(0, 0);
        ChunkCoordinate b = new ChunkCoordinate(1, 0);

        assertNotNull(detector.process(a, "minecraft:overworld", evidence(5, 30, "chests")));
        assertEquals(1, detector.activeClusters().size());

        assertNotNull(detector.process(b, "minecraft:overworld", evidence(3, 20, "shulker-boxes")));
        assertEquals(1, detector.activeClusters().size());
        assertEquals(2, detector.activeClusters().get(0).memberCount());
    }

    @Test
    void distantChunksSeparate() {
        ClusterDetector detector = new ClusterDetector();
        detector.configure(2, 25, 100, 500, 1500);

        ChunkCoordinate a = new ChunkCoordinate(0, 0);
        ChunkCoordinate b = new ChunkCoordinate(10, 0);

        assertNotNull(detector.process(a, "minecraft:overworld", evidence(5, 30, "chests")));
        assertNotNull(detector.process(b, "minecraft:overworld", evidence(3, 20, "shulker-boxes")));
        assertEquals(2, detector.activeClusters().size());
    }

    @Test
    void crossDimensionSeparation() {
        ClusterDetector detector = new ClusterDetector();
        detector.configure(2, 25, 100, 500, 1500);

        ChunkCoordinate coord = new ChunkCoordinate(0, 0);

        assertNotNull(detector.process(coord, "minecraft:overworld", evidence(5, 30, "chests")));
        assertNotNull(detector.process(coord, "minecraft:nether", evidence(3, 20, "shulker-boxes")));
        assertEquals(2, detector.activeClusters().size());
        assertEquals(1, detector.activeClusters().get(0).memberCount());
        assertEquals(1, detector.activeClusters().get(1).memberCount());
    }

    @Test
    void dedupSameChunk() {
        ClusterDetector detector = new ClusterDetector();
        detector.configure(2, 25, 100, 500, 1500);

        ChunkCoordinate coord = new ChunkCoordinate(0, 0);

        assertNotNull(detector.process(coord, "minecraft:overworld", evidence(5, 30, "chests")));
        assertNull(detector.process(coord, "minecraft:overworld", evidence(3, 50, "beacons")));
        assertEquals(1, detector.activeClusters().size());
        assertEquals(1, detector.activeClusters().get(0).memberCount());
    }

    @Test
    void bridgeMerge() {
        ClusterDetector detector = new ClusterDetector();
        detector.configure(2, 25, 100, 500, 1500);

        ChunkCoordinate a = new ChunkCoordinate(-2, 0);
        ChunkCoordinate b = new ChunkCoordinate(2, 0);
        ChunkCoordinate bridge = new ChunkCoordinate(0, 0);

        assertNotNull(detector.process(a, "minecraft:overworld", evidence(5, 30, "chests")));
        assertNotNull(detector.process(b, "minecraft:overworld", evidence(5, 30, "chests")));
        assertEquals(2, detector.activeClusters().size());

        assertNotNull(detector.process(bridge, "minecraft:overworld", evidence(5, 30, "beacons")));
        assertEquals(1, detector.activeClusters().size());
        assertEquals(3, detector.activeClusters().get(0).memberCount());
    }

    @Test
    void clusterCenterCalculation() {
        EvidenceCluster cluster = new EvidenceCluster(
            new ChunkCoordinate(0, 0), "minecraft:overworld", evidence(5, 30, "chests")
        );
        cluster.add(new ChunkCoordinate(1, 0), evidence(3, 20, "shulker-boxes"));

        assertEquals("X 16 Z 8", cluster.centerBlockString());
    }
}
