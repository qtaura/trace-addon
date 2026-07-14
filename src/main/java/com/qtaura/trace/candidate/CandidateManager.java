package com.qtaura.trace.candidate;

import com.qtaura.trace.cluster.EvidenceCluster;
import com.qtaura.trace.cluster.ProcessResult;
import com.qtaura.trace.cluster.ThreatLevel;

import java.util.*;

public class CandidateManager {
    private final IdentityHashMap<EvidenceCluster, InvestigationCandidate> candidateMap = new IdentityHashMap<>();
    private int nextId = 1;

    private int minCandidateLevelOrdinal = ThreatLevel.MEDIUM.ordinal();
    private double thresholdLow = 25;
    private double thresholdMedium = 100;
    private double thresholdHigh = 500;
    private double thresholdExtreme = 1500;

    public void configure(int minCandidateLevelOrdinal, double thresholdLow, double thresholdMedium, double thresholdHigh, double thresholdExtreme) {
        this.minCandidateLevelOrdinal = minCandidateLevelOrdinal;
        this.thresholdLow = thresholdLow;
        this.thresholdMedium = thresholdMedium;
        this.thresholdHigh = thresholdHigh;
        this.thresholdExtreme = thresholdExtreme;
    }

    public ClusterCandidateUpdate onClusterUpdated(ProcessResult result) {
        if (result.mergedCount() > 0) {
            return handleMerge(result);
        } else {
            return handleUpdate(result);
        }
    }

    private ClusterCandidateUpdate handleUpdate(ProcessResult result) {
        EvidenceCluster cluster = result.cluster();
        InvestigationCandidate existing = candidateMap.get(cluster);

        if (existing != null) {
            ThreatLevel previousLevel = existing.threatLevel();
            ThreatLevel currentLevel = classify(cluster.totalScore());
            existing.refresh(currentLevel);
            boolean upgraded = currentLevel.ordinal() > previousLevel.ordinal();
            return new ClusterCandidateUpdate(ClusterCandidateUpdate.Action.UPDATED, existing,
                previousLevel, currentLevel, upgraded, List.of());
        }

        ThreatLevel level = classify(cluster.totalScore());
        if (level.ordinal() >= minCandidateLevelOrdinal) {
            InvestigationCandidate created = new InvestigationCandidate(nextId++, cluster, level);
            candidateMap.put(cluster, created);
            return new ClusterCandidateUpdate(ClusterCandidateUpdate.Action.CREATED, created,
                ThreatLevel.NONE, level, true, List.of());
        }

        return new ClusterCandidateUpdate(ClusterCandidateUpdate.Action.NONE, null, null, null, false, List.of());
    }

    private ClusterCandidateUpdate handleMerge(ProcessResult result) {
        EvidenceCluster survivingCluster = result.cluster();
        List<EvidenceCluster> absorbedClusters = result.absorbedClusters();

        List<InvestigationCandidate> affected = new ArrayList<>();
        addIfPresent(affected, survivingCluster);
        for (EvidenceCluster absorbed : absorbedClusters) {
            addIfPresent(affected, absorbed);
        }

        if (affected.isEmpty()) {
            ThreatLevel level = classify(survivingCluster.totalScore());
            if (level.ordinal() >= minCandidateLevelOrdinal) {
                InvestigationCandidate created = new InvestigationCandidate(nextId++, survivingCluster, level);
                candidateMap.put(survivingCluster, created);
                return new ClusterCandidateUpdate(ClusterCandidateUpdate.Action.CREATED, created,
                    ThreatLevel.NONE, level, true, List.of());
            }
            return new ClusterCandidateUpdate(ClusterCandidateUpdate.Action.NONE, null, null, null, false, List.of());
        }

        affected.sort(Comparator.comparingInt(InvestigationCandidate::id));
        InvestigationCandidate survivor = affected.get(0);
        List<Integer> absorbedIds = new ArrayList<>();
        for (int i = 1; i < affected.size(); i++) {
            absorbedIds.add(affected.get(i).id());
        }

        ThreatLevel previousLevel = survivor.threatLevel();

        InvestigationState mergedState = applyMergePrecedence(affected);
        ThreatLevel currentLevel = classify(survivingCluster.totalScore());

        candidateMap.remove(survivingCluster);
        for (EvidenceCluster absorbed : absorbedClusters) {
            candidateMap.remove(absorbed);
        }

        if (mergedState == InvestigationState.INVESTIGATING) {
            InvestigationCandidate existingInvestigating = findInvestigatingExcluding(survivor.id());
            if (existingInvestigating != null) {
                mergedState = InvestigationState.NEW;
            }
        }

        survivor.rebind(survivingCluster, mergedState, currentLevel);
        candidateMap.put(survivingCluster, survivor);

        boolean upgraded = currentLevel.ordinal() > previousLevel.ordinal();

        return new ClusterCandidateUpdate(ClusterCandidateUpdate.Action.MERGED, survivor,
            previousLevel, currentLevel, upgraded, absorbedIds);
    }

    public StateTransitionResult transitionTo(int candidateId, InvestigationState newState) {
        InvestigationCandidate target = getCandidate(candidateId);
        if (target == null) {
            return new StateTransitionResult(StateTransitionResult.Status.NOT_FOUND, candidateId, null, null, -1);
        }

        InvestigationState oldState = target.state();
        if (oldState == newState) {
            return new StateTransitionResult(StateTransitionResult.Status.NO_CHANGE, candidateId, oldState, newState, -1);
        }

        int demotedId = -1;

        if (newState == InvestigationState.INVESTIGATING) {
            InvestigationCandidate currentInvestigating = findInvestigatingExcluding(candidateId);
            if (currentInvestigating != null) {
                demotedId = currentInvestigating.id();
                currentInvestigating.transitionTo(InvestigationState.NEW);
            }
        }

        target.transitionTo(newState);
        return new StateTransitionResult(StateTransitionResult.Status.SUCCESS, candidateId, oldState, newState, demotedId);
    }

    public InvestigationCandidate getCandidate(int id) {
        for (InvestigationCandidate c : candidateMap.values()) {
            if (c.id() == id) return c;
        }
        return null;
    }

    public InvestigationCandidate getCandidateForCluster(EvidenceCluster cluster) {
        return candidateMap.get(cluster);
    }

    public List<InvestigationCandidate> getAllCandidates() {
        List<InvestigationCandidate> list = new ArrayList<>(candidateMap.values());
        list.sort(Comparator.comparingInt(InvestigationCandidate::id));
        return Collections.unmodifiableList(list);
    }

    public List<InvestigationCandidate> getActiveCandidates() {
        List<InvestigationCandidate> list = new ArrayList<>();
        for (InvestigationCandidate c : candidateMap.values()) {
            if (c.state().isActive()) list.add(c);
        }
        list.sort(Comparator.comparingInt(InvestigationCandidate::id));
        return Collections.unmodifiableList(list);
    }

    public List<InvestigationCandidate> getCandidatesSortedByPriority(CandidateRanker ranker, int playerBlockX, int playerBlockZ, String playerDimension) {
        List<InvestigationCandidate> sorted = new ArrayList<>(getActiveCandidates());
        sorted.sort(Comparator.comparingDouble(c ->
            -ranker.computePriority(c, playerBlockX, playerBlockZ, playerDimension)));
        return Collections.unmodifiableList(sorted);
    }

    public InvestigationCandidate getHighestPriorityCandidate(CandidateRanker ranker, int playerBlockX, int playerBlockZ, String playerDimension) {
        InvestigationCandidate best = null;
        double bestPriority = Double.NEGATIVE_INFINITY;
        for (InvestigationCandidate c : candidateMap.values()) {
            if (!c.state().isActive()) continue;
            if (c.state() == InvestigationState.CONFIRMED) continue;
            double priority = ranker.computePriority(c, playerBlockX, playerBlockZ, playerDimension);
            if (priority > bestPriority) {
                bestPriority = priority;
                best = c;
            }
        }
        return best;
    }

    public InvestigationCandidate findInvestigating() {
        for (InvestigationCandidate c : candidateMap.values()) {
            if (c.state() == InvestigationState.INVESTIGATING) return c;
        }
        return null;
    }

    public int activeCandidateCount() {
        int count = 0;
        for (InvestigationCandidate c : candidateMap.values()) {
            if (c.state().isActive()) count++;
        }
        return count;
    }

    public void reset() {
        candidateMap.clear();
        nextId = 1;
    }

    public int currentIdCounter() {
        return nextId;
    }

    private void addIfPresent(List<InvestigationCandidate> list, EvidenceCluster cluster) {
        InvestigationCandidate c = candidateMap.get(cluster);
        if (c != null) list.add(c);
    }

    private InvestigationCandidate findInvestigatingExcluding(int excludeId) {
        for (InvestigationCandidate c : candidateMap.values()) {
            if (c.state() == InvestigationState.INVESTIGATING && c.id() != excludeId) return c;
        }
        return null;
    }

    static InvestigationState applyMergePrecedence(List<InvestigationCandidate> affected) {
        InvestigationState best = null;
        int bestPrec = -1;
        for (InvestigationCandidate c : affected) {
            int prec = InvestigationState.precedence(c.state());
            if (prec > bestPrec) {
                bestPrec = prec;
                best = c.state();
            }
        }
        return best != null ? best : InvestigationState.NEW;
    }

    private ThreatLevel classify(double score) {
        return ThreatLevel.classify(score, thresholdLow, thresholdMedium, thresholdHigh, thresholdExtreme);
    }
}
