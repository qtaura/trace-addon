package com.qtaura.trace.candidate;

import com.qtaura.trace.cluster.EvidenceCluster;
import com.qtaura.trace.cluster.ThreatLevel;

public class InvestigationCandidate {
    private final int id;
    private EvidenceCluster cluster;
    private InvestigationState state;
    private ThreatLevel threatLevel;
    private double evidenceScore;
    private int rawBlockCount;
    private int evidenceTypeCount;
    private int chunkCount;
    private int centerBlockX;
    private int centerBlockZ;

    InvestigationCandidate(int id, EvidenceCluster cluster, ThreatLevel threatLevel) {
        this.id = id;
        this.cluster = cluster;
        this.state = InvestigationState.NEW;
        this.threatLevel = threatLevel;
        refreshCache();
    }

    public int id() { return id; }
    public String dimension() { return cluster.dimension(); }
    public InvestigationState state() { return state; }
    public EvidenceCluster cluster() { return cluster; }
    public ThreatLevel threatLevel() { return threatLevel; }

    public double evidenceScore() { return evidenceScore; }
    public int rawBlockCount() { return rawBlockCount; }
    public int evidenceTypeCount() { return evidenceTypeCount; }
    public int chunkCount() { return chunkCount; }
    public int centerBlockX() { return centerBlockX; }
    public int centerBlockZ() { return centerBlockZ; }
    public long firstDetected() { return cluster.firstSeen(); }
    public long lastUpdated() { return cluster.lastSeen(); }

    void transitionTo(InvestigationState newState) {
        this.state = newState;
    }

    void rebind(EvidenceCluster newCluster, InvestigationState newState, ThreatLevel threatLevel) {
        this.cluster = newCluster;
        this.state = newState;
        this.threatLevel = threatLevel;
        refreshCache();
    }

    void refresh(ThreatLevel threatLevel) {
        this.threatLevel = threatLevel;
        refreshCache();
    }

    private void refreshCache() {
        evidenceScore = cluster.totalScore();
        rawBlockCount = cluster.totalRawCount();
        evidenceTypeCount = cluster.distinctTypes();
        chunkCount = cluster.memberCount();
        if (cluster.memberChunks().isEmpty()) {
            centerBlockX = 0;
            centerBlockZ = 0;
            return;
        }
        double sumX = 0, sumZ = 0;
        for (var p : cluster.memberChunks()) {
            sumX += (double) p.x() * 16 + 8;
            sumZ += (double) p.z() * 16 + 8;
        }
        centerBlockX = (int) Math.round(sumX / cluster.memberCount());
        centerBlockZ = (int) Math.round(sumZ / cluster.memberCount());
    }
}
