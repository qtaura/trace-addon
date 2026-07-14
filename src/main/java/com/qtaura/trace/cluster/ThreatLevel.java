package com.qtaura.trace.cluster;

public enum ThreatLevel {
    NONE,
    LOW,
    MEDIUM,
    HIGH,
    EXTREME;

    public static ThreatLevel classify(double score, double low, double medium, double high, double extreme) {
        if (score >= extreme) return EXTREME;
        if (score >= high) return HIGH;
        if (score >= medium) return MEDIUM;
        if (score >= low) return LOW;
        return NONE;
    }
}
