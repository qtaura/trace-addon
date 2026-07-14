package com.qtaura.trace.scanner;

import com.qtaura.trace.cluster.ThreatLevel;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EvidenceScorerTest {

    @Test
    void defaultWeightsAreCorrect() {
        assertEquals(20.0, EvidenceScorer.defaultWeight("shulker-boxes"), 0.001);
        assertEquals(20.0, EvidenceScorer.defaultWeight("beacons"), 0.001);
        assertEquals(12.0, EvidenceScorer.defaultWeight("ender-chests"), 0.001);
        assertEquals(5.0, EvidenceScorer.defaultWeight("chests"), 0.001);
        assertEquals(4.0, EvidenceScorer.defaultWeight("barrels"), 0.001);
        assertEquals(4.0, EvidenceScorer.defaultWeight("hoppers"), 0.001);
        assertEquals(3.0, EvidenceScorer.defaultWeight("blast-furnaces"), 0.001);
        assertEquals(3.0, EvidenceScorer.defaultWeight("dispensers"), 0.001);
        assertEquals(3.0, EvidenceScorer.defaultWeight("droppers"), 0.001);
        assertEquals(3.0, EvidenceScorer.defaultWeight("observers"), 0.001);
        assertEquals(3.0, EvidenceScorer.defaultWeight("pistons"), 0.001);
        assertEquals(3.0, EvidenceScorer.defaultWeight("nether-portals"), 0.001);
        assertEquals(2.0, EvidenceScorer.defaultWeight("furnaces"), 0.001);
        assertEquals(2.0, EvidenceScorer.defaultWeight("smokers"), 0.001);
        assertEquals(2.0, EvidenceScorer.defaultWeight("crafting-tables"), 0.001);
        assertEquals(1.0, EvidenceScorer.defaultWeight("sea-lanterns"), 0.001);
        assertEquals(0.2, EvidenceScorer.defaultWeight("glazed-terracotta"), 0.001);
        assertEquals(0.15, EvidenceScorer.defaultWeight("glass"), 0.001);
        assertEquals(0.15, EvidenceScorer.defaultWeight("concrete"), 0.001);
        assertEquals(0.15, EvidenceScorer.defaultWeight("quartz-blocks"), 0.001);
    }

    @Test
    void defaultDiversityBonuses() {
        assertEquals(0.0, EvidenceScorer.diversityBonusStatic(1, 0.05, 0.10, 0.15, 0.20), 0.001);
        assertEquals(0.05, EvidenceScorer.diversityBonusStatic(2, 0.05, 0.10, 0.15, 0.20), 0.001);
        assertEquals(0.10, EvidenceScorer.diversityBonusStatic(3, 0.05, 0.10, 0.15, 0.20), 0.001);
        assertEquals(0.15, EvidenceScorer.diversityBonusStatic(4, 0.05, 0.10, 0.15, 0.20), 0.001);
        assertEquals(0.20, EvidenceScorer.diversityBonusStatic(5, 0.05, 0.10, 0.15, 0.20), 0.001);
        assertEquals(0.20, EvidenceScorer.diversityBonusStatic(10, 0.05, 0.10, 0.15, 0.20), 0.001);
    }

    @Test
    void diversityBonusesAreConfigurable() {
        assertEquals(0.03, EvidenceScorer.diversityBonusStatic(2, 0.03, 0.08, 0.12, 0.18), 0.001);
        assertEquals(0.08, EvidenceScorer.diversityBonusStatic(3, 0.03, 0.08, 0.12, 0.18), 0.001);
        assertEquals(0.12, EvidenceScorer.diversityBonusStatic(4, 0.03, 0.08, 0.12, 0.18), 0.001);
        assertEquals(0.18, EvidenceScorer.diversityBonusStatic(5, 0.03, 0.08, 0.12, 0.18), 0.001);
    }

    @Test
    void threatLevelClassification() {
        assertEquals(ThreatLevel.NONE, ThreatLevel.classify(0, 25, 100, 500, 1500));
        assertEquals(ThreatLevel.NONE, ThreatLevel.classify(24, 25, 100, 500, 1500));
        assertEquals(ThreatLevel.LOW, ThreatLevel.classify(25, 25, 100, 500, 1500));
        assertEquals(ThreatLevel.LOW, ThreatLevel.classify(99, 25, 100, 500, 1500));
        assertEquals(ThreatLevel.MEDIUM, ThreatLevel.classify(100, 25, 100, 500, 1500));
        assertEquals(ThreatLevel.MEDIUM, ThreatLevel.classify(499, 25, 100, 500, 1500));
        assertEquals(ThreatLevel.HIGH, ThreatLevel.classify(500, 25, 100, 500, 1500));
        assertEquals(ThreatLevel.HIGH, ThreatLevel.classify(1499, 25, 100, 500, 1500));
        assertEquals(ThreatLevel.EXTREME, ThreatLevel.classify(1500, 25, 100, 500, 1500));
        assertEquals(ThreatLevel.EXTREME, ThreatLevel.classify(5000, 25, 100, 500, 1500));
    }

    @Test
    void threatLevelThresholdsAreConfigurable() {
        assertEquals(ThreatLevel.LOW, ThreatLevel.classify(50, 50, 200, 1000, 3000));
        assertEquals(ThreatLevel.MEDIUM, ThreatLevel.classify(200, 50, 200, 1000, 3000));
        assertEquals(ThreatLevel.HIGH, ThreatLevel.classify(1000, 50, 200, 1000, 3000));
        assertEquals(ThreatLevel.EXTREME, ThreatLevel.classify(3000, 50, 200, 1000, 3000));
    }
}
