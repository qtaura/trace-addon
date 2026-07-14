package com.qtaura.trace.scanner;

import java.util.Optional;
import java.util.Set;

public class ScoredScanResult {
    private final ScanResult raw;
    private final int rawTotal;
    private final double weightedScore;
    private final double diversityBonusAdded;
    private final Set<String> activeCategories;

    public ScoredScanResult(ScanResult raw, double weightedScore, double diversityBonusAdded, Set<String> activeCategories) {
        this.raw = raw;
        this.rawTotal = raw.total();
        this.weightedScore = weightedScore;
        this.diversityBonusAdded = diversityBonusAdded;
        this.activeCategories = Set.copyOf(activeCategories);
    }

    public ScoredScanResult(int rawTotal, double weightedScore, double diversityBonusAdded, Set<String> activeCategories) {
        this.raw = null;
        this.rawTotal = rawTotal;
        this.weightedScore = weightedScore;
        this.diversityBonusAdded = diversityBonusAdded;
        this.activeCategories = Set.copyOf(activeCategories);
    }

    public Optional<ScanResult> raw() {
        return Optional.ofNullable(raw);
    }

    public int rawTotal() {
        return rawTotal;
    }

    public double weightedScore() {
        return weightedScore;
    }

    public double diversityBonusAdded() {
        return diversityBonusAdded;
    }

    public Set<String> activeCategories() {
        return activeCategories;
    }

    public int distinctTypes() {
        return activeCategories.size();
    }

    public double finalScore() {
        return weightedScore + diversityBonusAdded;
    }
}
