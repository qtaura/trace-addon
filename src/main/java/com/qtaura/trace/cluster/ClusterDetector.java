package com.qtaura.trace.cluster;

import com.qtaura.trace.scanner.ScoredScanResult;
import java.util.*;

public class ClusterDetector {
    private final List<EvidenceCluster> clusters = new ArrayList<>();

    private record ChunkIdentity(String dimension, int x, int z) {}
    private final Set<ChunkIdentity> processedChunks = new HashSet<>();

    private int radius;
    private double thresholdLow;
    private double thresholdMedium;
    private double thresholdHigh;
    private double thresholdExtreme;

    public void configure(int radius, double low, double medium, double high, double extreme) {
        this.radius = radius;
        this.thresholdLow = low;
        this.thresholdMedium = medium;
        this.thresholdHigh = high;
        this.thresholdExtreme = extreme;
    }

    public ProcessResult process(ChunkCoordinate coord, String dimension, ScoredScanResult scored) {
        if (scored.activeCategories().isEmpty() || scored.finalScore() <= 0) {
            return null;
        }

        ChunkIdentity id = new ChunkIdentity(dimension, coord.x(), coord.z());
        if (!processedChunks.add(id)) return null;

        List<EvidenceCluster> nearby = findNearbyClusters(dimension, coord);

        EvidenceCluster target;
        ThreatLevel oldLevel;
        boolean isNewCluster;
        int mergedCount;
        List<EvidenceCluster> absorbedClusters = new ArrayList<>();

        if (nearby.isEmpty()) {
            target = new EvidenceCluster(coord, dimension, scored);
            clusters.add(target);
            oldLevel = ThreatLevel.NONE;
            isNewCluster = true;
            mergedCount = 0;
        } else {
            target = nearby.get(0);
            oldLevel = classify(target.totalScore());
            isNewCluster = false;
            mergedCount = nearby.size() - 1;

            for (int i = 1; i < nearby.size(); i++) {
                EvidenceCluster other = nearby.get(i);
                if (other != target) {
                    absorbedClusters.add(other);
                    target.absorb(other);
                    clusters.remove(other);
                }
            }

            target.add(coord, scored);
        }

        ThreatLevel newLevel = classify(target.totalScore());

        return new ProcessResult(target, oldLevel, newLevel, isNewCluster, mergedCount, absorbedClusters);
    }

    private List<EvidenceCluster> findNearbyClusters(String dimension, ChunkCoordinate pos) {
        List<EvidenceCluster> nearby = new ArrayList<>();
        for (EvidenceCluster cluster : clusters) {
            if (!cluster.dimension().equals(dimension)) continue;
            for (ChunkCoordinate member : cluster.memberChunks()) {
                if (pos.chebyshevDistance(member) <= radius) {
                    nearby.add(cluster);
                    break;
                }
            }
        }
        return nearby;
    }

    private ThreatLevel classify(double score) {
        return ThreatLevel.classify(score, thresholdLow, thresholdMedium, thresholdHigh, thresholdExtreme);
    }

    public void reset() {
        clusters.clear();
        processedChunks.clear();
    }

    public List<EvidenceCluster> activeClusters() {
        return Collections.unmodifiableList(clusters);
    }

    public int processedChunkCount() {
        return processedChunks.size();
    }
}
