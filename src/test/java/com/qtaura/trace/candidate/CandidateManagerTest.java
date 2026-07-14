package com.qtaura.trace.candidate;

import com.qtaura.trace.cluster.ChunkCoordinate;
import com.qtaura.trace.cluster.EvidenceCluster;
import com.qtaura.trace.cluster.ProcessResult;
import com.qtaura.trace.cluster.ThreatLevel;
import com.qtaura.trace.scanner.ScoredScanResult;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Set;
import static com.qtaura.trace.cluster.ThreatLevel.*;
import static com.qtaura.trace.candidate.ClusterCandidateUpdate.Action;
import static org.junit.jupiter.api.Assertions.*;

class CandidateManagerTest {

    private static ScoredScanResult evidence(int rawTotal, double score, String... categories) {
        return new ScoredScanResult(rawTotal, score, 0, Set.of(categories));
    }

    private static CandidateManager createManager(int minOrdinal) {
        CandidateManager m = new CandidateManager();
        m.configure(minOrdinal, 25, 100, 500, 1500);
        return m;
    }

    @Test
    void qualifyingClusterCreatesCandidate() {
        CandidateManager manager = createManager(MEDIUM.ordinal());
        var cluster = new EvidenceCluster(new ChunkCoordinate(0, 0), "overworld", evidence(10, 200, "chests"));

        var update = manager.onClusterUpdated(new ProcessResult(cluster, NONE, MEDIUM, true, 0));

        assertEquals(Action.CREATED, update.action());
        assertEquals(1, update.candidate().id());
        assertEquals(InvestigationState.NEW, update.candidate().state());
        assertEquals(1, manager.activeCandidateCount());
    }

    @Test
    void belowMinimumDoesNotCreateCandidate() {
        CandidateManager manager = createManager(MEDIUM.ordinal());
        var cluster = new EvidenceCluster(new ChunkCoordinate(0, 0), "overworld", evidence(5, 20, "chests"));

        var update = manager.onClusterUpdated(new ProcessResult(cluster, NONE, LOW, true, 0));

        assertEquals(Action.NONE, update.action());
        assertEquals(0, manager.activeCandidateCount());
    }

    @Test
    void belowMinimumClusterCreatesCandidateAfterUpgrade() {
        CandidateManager manager = createManager(MEDIUM.ordinal());
        var cluster = new EvidenceCluster(new ChunkCoordinate(0, 0), "overworld", evidence(5, 20, "chests"));

        var first = manager.onClusterUpdated(new ProcessResult(cluster, NONE, LOW, true, 0));
        assertEquals(Action.NONE, first.action());
        assertEquals(0, manager.activeCandidateCount());

        cluster.add(new ChunkCoordinate(1, 0), evidence(10, 100, "beacons"));
        var second = manager.onClusterUpdated(new ProcessResult(cluster, LOW, MEDIUM, false, 0));

        assertEquals(Action.CREATED, second.action());
        assertEquals(1, second.candidate().id());
        assertEquals(1, manager.activeCandidateCount());
    }

    @Test
    void clusterUpdatePreservesCandidateId() {
        CandidateManager manager = createManager(MEDIUM.ordinal());
        var cluster = new EvidenceCluster(new ChunkCoordinate(0, 0), "overworld", evidence(10, 200, "chests"));

        manager.onClusterUpdated(new ProcessResult(cluster, NONE, MEDIUM, true, 0));
        assertEquals(1, manager.getCandidate(1).id());

        cluster.add(new ChunkCoordinate(1, 0), evidence(5, 50, "beacons"));
        var update = manager.onClusterUpdated(new ProcessResult(cluster, MEDIUM, MEDIUM, false, 0));

        assertEquals(Action.UPDATED, update.action());
        assertEquals(1, update.candidate().id());
    }

    @Test
    void clusterUpdatePreservesState() {
        CandidateManager manager = createManager(MEDIUM.ordinal());
        var cluster = new EvidenceCluster(new ChunkCoordinate(0, 0), "overworld", evidence(10, 200, "chests"));

        manager.onClusterUpdated(new ProcessResult(cluster, NONE, MEDIUM, true, 0));
        manager.transitionTo(1, InvestigationState.CONFIRMED);

        cluster.add(new ChunkCoordinate(1, 0), evidence(5, 50, "beacons"));
        var update = manager.onClusterUpdated(new ProcessResult(cluster, MEDIUM, MEDIUM, false, 0));

        assertEquals(Action.UPDATED, update.action());
        assertEquals(InvestigationState.CONFIRMED, update.candidate().state());
    }

    @Test
    void bridgeMergeLeavesOneCandidate() {
        CandidateManager manager = createManager(MEDIUM.ordinal());
        var a = new EvidenceCluster(new ChunkCoordinate(-2, 0), "overworld", evidence(10, 200, "chests"));
        var b = new EvidenceCluster(new ChunkCoordinate(2, 0), "overworld", evidence(10, 200, "beacons"));

        manager.onClusterUpdated(new ProcessResult(a, NONE, MEDIUM, true, 0));
        manager.onClusterUpdated(new ProcessResult(b, NONE, MEDIUM, true, 0));
        assertEquals(2, manager.activeCandidateCount());

        a.absorb(b);
        var update = manager.onClusterUpdated(new ProcessResult(a, MEDIUM, HIGH, false, 1, List.of(b)));

        assertEquals(Action.MERGED, update.action());
        assertEquals(1, manager.activeCandidateCount());
    }

    @Test
    void bridgeMergeKeepsOldestId() {
        CandidateManager manager = createManager(MEDIUM.ordinal());
        var a = new EvidenceCluster(new ChunkCoordinate(-2, 0), "overworld", evidence(10, 200, "chests"));
        var b = new EvidenceCluster(new ChunkCoordinate(2, 0), "overworld", evidence(10, 200, "beacons"));

        manager.onClusterUpdated(new ProcessResult(b, NONE, MEDIUM, true, 0)); // candidate 1
        manager.onClusterUpdated(new ProcessResult(a, NONE, MEDIUM, true, 0)); // candidate 2

        a.absorb(b);
        var update = manager.onClusterUpdated(new ProcessResult(a, MEDIUM, HIGH, false, 1, List.of(b)));

        assertEquals(1, update.candidate().id());
    }

    @Test
    void oldestIdSurvivesFromAbsorbedCluster() {
        CandidateManager manager = createManager(MEDIUM.ordinal());
        var survivor = new EvidenceCluster(new ChunkCoordinate(2, 0), "overworld", evidence(10, 200, "beacons"));
        var absorbed = new EvidenceCluster(new ChunkCoordinate(-2, 0), "overworld", evidence(10, 200, "chests"));

        manager.onClusterUpdated(new ProcessResult(survivor, NONE, MEDIUM, true, 0)); // candidate 1
        manager.onClusterUpdated(new ProcessResult(absorbed, NONE, MEDIUM, true, 0)); // candidate 2

        survivor.absorb(absorbed);
        var update = manager.onClusterUpdated(new ProcessResult(survivor, MEDIUM, HIGH, false, 1, List.of(absorbed)));

        assertEquals(1, update.candidate().id());
        assertEquals(1, manager.activeCandidateCount());
    }

    @Test
    void absorbedCandidateReboundToSurvivor() {
        CandidateManager manager = createManager(MEDIUM.ordinal());
        var survivor = new EvidenceCluster(new ChunkCoordinate(2, 0), "overworld", evidence(5, 20, "chests")); // LOW, no candidate
        var absorbed = new EvidenceCluster(new ChunkCoordinate(-2, 0), "overworld", evidence(10, 200, "beacons"));

        manager.onClusterUpdated(new ProcessResult(absorbed, NONE, MEDIUM, true, 0)); // candidate 1
        assertEquals(1, manager.activeCandidateCount());

        survivor.absorb(absorbed);
        var update = manager.onClusterUpdated(new ProcessResult(survivor, NONE, MEDIUM, false, 1, List.of(absorbed)));

        assertEquals(Action.MERGED, update.action());
        assertEquals(1, update.candidate().id());
        assertSame(survivor, update.candidate().cluster());
        assertEquals(1, manager.activeCandidateCount());
    }

    @Test
    void mergeStatePrecedenceConfirmedWins() {
        CandidateManager manager = createManager(MEDIUM.ordinal());
        var a = new EvidenceCluster(new ChunkCoordinate(0, 0), "overworld", evidence(10, 200, "chests"));
        var b = new EvidenceCluster(new ChunkCoordinate(3, 0), "overworld", evidence(10, 200, "beacons"));

        manager.onClusterUpdated(new ProcessResult(a, NONE, MEDIUM, true, 0));
        manager.onClusterUpdated(new ProcessResult(b, NONE, MEDIUM, true, 0));
        manager.transitionTo(1, InvestigationState.CONFIRMED);
        manager.transitionTo(2, InvestigationState.IGNORED);

        a.absorb(b);
        var update = manager.onClusterUpdated(new ProcessResult(a, MEDIUM, HIGH, false, 1, List.of(b)));

        assertEquals(InvestigationState.CONFIRMED, update.candidate().state());
    }

    @Test
    void mergeStatePrecedenceFromAbsorbed() {
        CandidateManager manager = createManager(MEDIUM.ordinal());
        var a = new EvidenceCluster(new ChunkCoordinate(0, 0), "overworld", evidence(10, 200, "chests"));
        var b = new EvidenceCluster(new ChunkCoordinate(3, 0), "overworld", evidence(10, 200, "beacons"));

        manager.onClusterUpdated(new ProcessResult(a, NONE, MEDIUM, true, 0)); // candidate 1
        manager.onClusterUpdated(new ProcessResult(b, NONE, MEDIUM, true, 0)); // candidate 2
        manager.transitionTo(2, InvestigationState.CONFIRMED);

        a.absorb(b);
        var update = manager.onClusterUpdated(new ProcessResult(a, MEDIUM, HIGH, false, 1, List.of(b)));

        assertEquals(1, update.candidate().id());
        assertEquals(InvestigationState.CONFIRMED, update.candidate().state());
    }

    @Test
    void ignoredCandidatesExcludedFromActive() {
        CandidateManager manager = createManager(MEDIUM.ordinal());
        var a = new EvidenceCluster(new ChunkCoordinate(0, 0), "overworld", evidence(10, 200, "chests"));
        var b = new EvidenceCluster(new ChunkCoordinate(3, 0), "overworld", evidence(10, 200, "beacons"));

        manager.onClusterUpdated(new ProcessResult(a, NONE, MEDIUM, true, 0));
        manager.onClusterUpdated(new ProcessResult(b, NONE, MEDIUM, true, 0));
        manager.transitionTo(2, InvestigationState.IGNORED);

        assertEquals(1, manager.activeCandidateCount());
        assertEquals(1, manager.getActiveCandidates().get(0).id());
    }

    @Test
    void confirmedNotSelectedAsHighestPriority() {
        CandidateManager manager = createManager(MEDIUM.ordinal());
        CandidateRanker ranker = new CandidateRanker();
        ranker.configure(1.0, 25, 10, 5, 200);

        var a = new EvidenceCluster(new ChunkCoordinate(0, 0), "overworld", evidence(10, 200, "chests"));
        var b = new EvidenceCluster(new ChunkCoordinate(10, 0), "overworld", evidence(10, 150, "beacons"));

        manager.onClusterUpdated(new ProcessResult(a, NONE, MEDIUM, true, 0)); // candidate 1
        manager.onClusterUpdated(new ProcessResult(b, NONE, MEDIUM, true, 0)); // candidate 2
        manager.transitionTo(1, InvestigationState.CONFIRMED);

        InvestigationCandidate best = manager.getHighestPriorityCandidate(ranker, 0, 0, "overworld");
        assertNotNull(best);
        assertEquals(2, best.id()); // candidate 2 (MEDIUM, NEW) should be picked over candidate 1 (MEDIUM, CONFIRMED)
    }

    @Test
    void onlyOneCandidateMayBeInvestigating() {
        CandidateManager manager = createManager(MEDIUM.ordinal());
        var a = new EvidenceCluster(new ChunkCoordinate(0, 0), "overworld", evidence(10, 200, "chests"));
        var b = new EvidenceCluster(new ChunkCoordinate(3, 0), "overworld", evidence(10, 200, "beacons"));

        manager.onClusterUpdated(new ProcessResult(a, NONE, MEDIUM, true, 0));
        manager.onClusterUpdated(new ProcessResult(b, NONE, MEDIUM, true, 0));

        manager.transitionTo(1, InvestigationState.INVESTIGATING);
        assertEquals(1, manager.findInvestigating().id());

        var result = manager.transitionTo(2, InvestigationState.INVESTIGATING);
        assertEquals(StateTransitionResult.Status.SUCCESS, result.status());
        assertEquals(1, result.demotedCandidateId());

        assertEquals(2, manager.findInvestigating().id());
        assertEquals(InvestigationState.NEW, manager.getCandidate(1).state());
    }

    @Test
    void mergeCannotLeaveTwoInvestigating() {
        CandidateManager manager = createManager(MEDIUM.ordinal());
        var a = new EvidenceCluster(new ChunkCoordinate(0, 0), "overworld", evidence(10, 200, "chests"));
        var b = new EvidenceCluster(new ChunkCoordinate(3, 0), "overworld", evidence(10, 200, "beacons"));
        var c = new EvidenceCluster(new ChunkCoordinate(6, 0), "overworld", evidence(10, 200, "shulker-boxes"));

        manager.onClusterUpdated(new ProcessResult(a, NONE, MEDIUM, true, 0)); // candidate 1
        manager.onClusterUpdated(new ProcessResult(b, NONE, MEDIUM, true, 0)); // candidate 2
        manager.onClusterUpdated(new ProcessResult(c, NONE, MEDIUM, true, 0)); // candidate 3

        manager.getCandidate(1).transitionTo(InvestigationState.INVESTIGATING);
        manager.getCandidate(2).transitionTo(InvestigationState.INVESTIGATING);
        assertEquals(2, countInvestigating(manager));

        c.absorb(b);
        var update = manager.onClusterUpdated(new ProcessResult(c, MEDIUM, HIGH, false, 1, List.of(b)));

        assertEquals(Action.MERGED, update.action());
        assertEquals(2, update.candidate().id());
        assertEquals(1, countInvestigating(manager));
        assertEquals(1, manager.findInvestigating().id());
    }

    @Test
    void resetReturnsToNew() {
        CandidateManager manager = createManager(MEDIUM.ordinal());
        var cluster = new EvidenceCluster(new ChunkCoordinate(0, 0), "overworld", evidence(10, 200, "chests"));

        manager.onClusterUpdated(new ProcessResult(cluster, NONE, MEDIUM, true, 0));
        manager.transitionTo(1, InvestigationState.CONFIRMED);
        manager.transitionTo(1, InvestigationState.IGNORED);

        manager.transitionTo(1, InvestigationState.NEW);
        assertEquals(InvestigationState.NEW, manager.getCandidate(1).state());
    }

    @Test
    void mergeUpgradeReportsCorrectLevels() {
        CandidateManager manager = createManager(MEDIUM.ordinal());
        var a = new EvidenceCluster(new ChunkCoordinate(-2, 0), "overworld", evidence(10, 200, "chests"));
        var b = new EvidenceCluster(new ChunkCoordinate(2, 0), "overworld", evidence(10, 100, "beacons"));

        manager.onClusterUpdated(new ProcessResult(a, NONE, MEDIUM, true, 0)); // candidate 1
        assertEquals(MEDIUM, manager.getCandidate(1).threatLevel());

        b.add(new ChunkCoordinate(3, 0), evidence(20, 300, "shulker-boxes")); // b now 400 total → MEDIUM
        manager.onClusterUpdated(new ProcessResult(b, NONE, MEDIUM, true, 0)); // candidate 2

        a.absorb(b); // a now has 200 + 400 = 600 → HIGH
        var update = manager.onClusterUpdated(new ProcessResult(a, MEDIUM, HIGH, false, 1, List.of(b)));

        assertEquals(Action.MERGED, update.action());
        assertEquals(MEDIUM, update.previousLevel());
        assertEquals(HIGH, update.currentLevel());
        assertTrue(update.levelUpgraded());
    }

    @Test
    void getCandidatesSortedByPriorityDescendingOrder() {
        CandidateManager manager = createManager(MEDIUM.ordinal());
        CandidateRanker ranker = new CandidateRanker();
        ranker.configure(1.0, 25, 10, 5, 200);

        var a = new EvidenceCluster(new ChunkCoordinate(0, 0), "overworld", evidence(10, 50, "chests"));
        var b = new EvidenceCluster(new ChunkCoordinate(10, 0), "overworld", evidence(10, 200, "beacons"));
        var c = new EvidenceCluster(new ChunkCoordinate(20, 0), "overworld", evidence(10, 100, "shulker-boxes"));

        manager.onClusterUpdated(new ProcessResult(a, NONE, LOW, true, 0)); // score 50, LOW, no candidate
        manager.onClusterUpdated(new ProcessResult(b, NONE, MEDIUM, true, 0)); // candidate 1
        manager.onClusterUpdated(new ProcessResult(c, NONE, MEDIUM, true, 0)); // candidate 2

        // Call once — must not throw UnsupportedOperationException
        List<InvestigationCandidate> byPriority = manager.getCandidatesSortedByPriority(ranker, 0, 0, "overworld");
        assertEquals(2, byPriority.size());
        assertEquals(1, byPriority.get(0).id()); // candidate 1 has higher score → higher priority
        assertEquals(2, byPriority.get(1).id());

        // Call repeatedly — must not mutate manager state
        for (int i = 0; i < 5; i++) {
            manager.getCandidatesSortedByPriority(ranker, 0, 0, "overworld");
        }

        // Active candidates must still be ID-sorted (not corrupted by sort)
        List<InvestigationCandidate> active = manager.getActiveCandidates();
        assertEquals(2, active.size());
        assertEquals(1, active.get(0).id());
        assertEquals(2, active.get(1).id());
    }

    private static int countInvestigating(CandidateManager manager) {
        int count = 0;
        for (InvestigationCandidate c : manager.getAllCandidates()) {
            if (c.state() == InvestigationState.INVESTIGATING) count++;
        }
        return count;
    }
}
