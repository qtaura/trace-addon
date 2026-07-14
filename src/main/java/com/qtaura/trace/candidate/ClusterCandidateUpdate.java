package com.qtaura.trace.candidate;

import com.qtaura.trace.cluster.ThreatLevel;
import java.util.List;

public class ClusterCandidateUpdate {
    public enum Action { NONE, CREATED, UPDATED, MERGED }

    private final Action action;
    private final InvestigationCandidate candidate;
    private final ThreatLevel previousLevel;
    private final ThreatLevel currentLevel;
    private final boolean levelUpgraded;
    private final List<Integer> absorbedCandidateIds;

    public ClusterCandidateUpdate(Action action, InvestigationCandidate candidate, ThreatLevel previousLevel, ThreatLevel currentLevel, boolean levelUpgraded, List<Integer> absorbedCandidateIds) {
        this.action = action;
        this.candidate = candidate;
        this.previousLevel = previousLevel;
        this.currentLevel = currentLevel;
        this.levelUpgraded = levelUpgraded;
        this.absorbedCandidateIds = absorbedCandidateIds != null ? List.copyOf(absorbedCandidateIds) : List.of();
    }

    public Action action() { return action; }
    public InvestigationCandidate candidate() { return candidate; }
    public ThreatLevel previousLevel() { return previousLevel; }
    public ThreatLevel currentLevel() { return currentLevel; }
    public boolean levelUpgraded() { return levelUpgraded; }
    public List<Integer> absorbedCandidateIds() { return absorbedCandidateIds; }
}
