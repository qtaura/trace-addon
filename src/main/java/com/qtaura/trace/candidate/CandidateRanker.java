package com.qtaura.trace.candidate;

public class CandidateRanker {
    private double scoreMultiplier = 1.0;
    private double diversityPointsPerType = 25.0;
    private double chunkPointsPerChunk = 10.0;
    private double distancePenaltyPer1000 = 5.0;
    private double crossDimensionPenalty = 200.0;

    public void configure(double scoreMultiplier, double diversityPointsPerType, double chunkPointsPerChunk, double distancePenaltyPer1000, double crossDimensionPenalty) {
        this.scoreMultiplier = scoreMultiplier;
        this.diversityPointsPerType = diversityPointsPerType;
        this.chunkPointsPerChunk = chunkPointsPerChunk;
        this.distancePenaltyPer1000 = distancePenaltyPer1000;
        this.crossDimensionPenalty = crossDimensionPenalty;
    }

    public double computePriority(InvestigationCandidate candidate, int playerBlockX, int playerBlockZ, String playerDimension) {
        double priority = candidate.evidenceScore() * scoreMultiplier
            + candidate.evidenceTypeCount() * diversityPointsPerType
            + candidate.chunkCount() * chunkPointsPerChunk;

        String candidateDim = candidate.dimension();
        if (candidateDim.equals(playerDimension)) {
            double dx = candidate.centerBlockX() - playerBlockX;
            double dz = candidate.centerBlockZ() - playerBlockZ;
            double distance = Math.sqrt(dx * dx + dz * dz);
            priority -= (distance / 1000.0) * distancePenaltyPer1000;
        } else {
            priority -= crossDimensionPenalty;
        }

        return priority;
    }

    public double scoreMultiplier() { return scoreMultiplier; }
    public double diversityPointsPerType() { return diversityPointsPerType; }
    public double chunkPointsPerChunk() { return chunkPointsPerChunk; }
    public double distancePenaltyPer1000() { return distancePenaltyPer1000; }
    public double crossDimensionPenalty() { return crossDimensionPenalty; }
}
