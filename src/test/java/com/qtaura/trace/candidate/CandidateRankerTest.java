package com.qtaura.trace.candidate;

import com.qtaura.trace.cluster.ChunkCoordinate;
import com.qtaura.trace.cluster.EvidenceCluster;
import com.qtaura.trace.cluster.ProcessResult;
import com.qtaura.trace.cluster.ThreatLevel;
import com.qtaura.trace.scanner.ScoredScanResult;
import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class CandidateRankerTest {

    private static ScoredScanResult evidence(int rawTotal, double score, String... categories) {
        return new ScoredScanResult(rawTotal, score, 0, Set.of(categories));
    }

    private static InvestigationCandidate makeCandidate(EvidenceCluster cluster) {
        CandidateManager m = new CandidateManager();
        m.configure(ThreatLevel.MEDIUM.ordinal(), 25, 100, 500, 1500);
        m.onClusterUpdated(new ProcessResult(cluster, ThreatLevel.NONE, ThreatLevel.MEDIUM, true, 0));
        return m.getCandidate(1);
    }

    @Test
    void sameDimensionDistanceCalculation() {
        CandidateRanker ranker = new CandidateRanker();
        ranker.configure(1.0, 0, 0, 5, 200);

        var cluster = new EvidenceCluster(new ChunkCoordinate(0, 0), "minecraft:overworld", evidence(10, 100, "chests"));
        InvestigationCandidate c = makeCandidate(cluster);
        assertEquals(8, c.centerBlockX());
        assertEquals(8, c.centerBlockZ());

        double priority = ranker.computePriority(c, 1000, 0, "minecraft:overworld");
        double dx = 8 - 1000;
        double dz = 8 - 0;
        double expectedScore = 100 * 1.0;
        double distance = Math.sqrt(dx * dx + dz * dz);
        double expectedPenalty = (distance / 1000.0) * 5;
        double expected = expectedScore - expectedPenalty;
        assertEquals(expected, priority, 0.001);
    }

    @Test
    void rankingFormulaWithConfigurableValues() {
        CandidateRanker ranker = new CandidateRanker();
        ranker.configure(2.0, 50, 20, 10, 500);

        var cluster = new EvidenceCluster(new ChunkCoordinate(5, 3), "minecraft:overworld", evidence(15, 150, "chests", "beacons", "shulker-boxes"));
        InvestigationCandidate c = makeCandidate(cluster);
        assertEquals(5 * 16 + 8, c.centerBlockX());
        assertEquals(3 * 16 + 8, c.centerBlockZ());

        double priority = ranker.computePriority(c, 0, 0, "minecraft:overworld");
        double expectedScore = 150 * 2.0;
        double expectedDiversity = 3 * 50.0;
        double expectedChunks = 1 * 20.0;
        double dx = c.centerBlockX();
        double dz = c.centerBlockZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        double expectedPenalty = (distance / 1000.0) * 10;
        double expected = expectedScore + expectedDiversity + expectedChunks - expectedPenalty;
        assertEquals(expected, priority, 0.001);
    }

    @Test
    void crossDimensionRankingPenalty() {
        CandidateRanker ranker = new CandidateRanker();
        ranker.configure(1.0, 0, 0, 5, 200);

        var cluster = new EvidenceCluster(new ChunkCoordinate(0, 0), "minecraft:nether", evidence(10, 100, "chests"));
        InvestigationCandidate c = makeCandidate(cluster);

        double priority = ranker.computePriority(c, 0, 0, "minecraft:overworld");
        assertEquals(100.0 - 200.0, priority, 0.001);
    }
}
