package com.qtaura.trace.cluster;

public class ProcessResult {
    private final EvidenceCluster cluster;
    private final ThreatLevel previousLevel;
    private final ThreatLevel newLevel;
    private final boolean isNewCluster;
    private final int mergedCount;

    public ProcessResult(EvidenceCluster cluster, ThreatLevel previousLevel, ThreatLevel newLevel, boolean isNewCluster, int mergedCount) {
        this.cluster = cluster;
        this.previousLevel = previousLevel;
        this.newLevel = newLevel;
        this.isNewCluster = isNewCluster;
        this.mergedCount = mergedCount;
    }

    public EvidenceCluster cluster() { return cluster; }
    public ThreatLevel previousLevel() { return previousLevel; }
    public ThreatLevel newLevel() { return newLevel; }
    public boolean isNewCluster() { return isNewCluster; }
    public int mergedCount() { return mergedCount; }

    public boolean isEscalation() {
        return newLevel.ordinal() > previousLevel.ordinal();
    }
}
