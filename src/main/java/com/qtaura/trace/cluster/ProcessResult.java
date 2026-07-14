package com.qtaura.trace.cluster;

import java.util.Collections;
import java.util.List;

public class ProcessResult {
    private final EvidenceCluster cluster;
    private final ThreatLevel previousLevel;
    private final ThreatLevel newLevel;
    private final boolean isNewCluster;
    private final int mergedCount;
    private final List<EvidenceCluster> absorbedClusters;

    public ProcessResult(EvidenceCluster cluster, ThreatLevel previousLevel, ThreatLevel newLevel, boolean isNewCluster, int mergedCount) {
        this(cluster, previousLevel, newLevel, isNewCluster, mergedCount, List.of());
    }

    public ProcessResult(EvidenceCluster cluster, ThreatLevel previousLevel, ThreatLevel newLevel, boolean isNewCluster, int mergedCount, List<EvidenceCluster> absorbedClusters) {
        this.cluster = cluster;
        this.previousLevel = previousLevel;
        this.newLevel = newLevel;
        this.isNewCluster = isNewCluster;
        this.mergedCount = mergedCount;
        this.absorbedClusters = absorbedClusters != null ? List.copyOf(absorbedClusters) : List.of();
    }

    public EvidenceCluster cluster() { return cluster; }
    public ThreatLevel previousLevel() { return previousLevel; }
    public ThreatLevel newLevel() { return newLevel; }
    public boolean isNewCluster() { return isNewCluster; }
    public int mergedCount() { return mergedCount; }
    public List<EvidenceCluster> absorbedClusters() { return absorbedClusters; }

    public boolean isEscalation() {
        return newLevel.ordinal() > previousLevel.ordinal();
    }
}
