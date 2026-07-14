package com.qtaura.trace.cluster;

import com.qtaura.trace.scanner.ScoredScanResult;
import java.util.*;

public class EvidenceCluster {
    private final String dimension;
    private final LinkedHashMap<ChunkCoordinate, ScoredScanResult> members = new LinkedHashMap<>();
    private final long firstSeen;
    private long lastSeen;

    public EvidenceCluster(ChunkCoordinate pos, String dimension, ScoredScanResult first) {
        this.dimension = dimension;
        this.members.put(pos, first);
        this.firstSeen = System.currentTimeMillis();
        this.lastSeen = this.firstSeen;
    }

    public String dimension() { return dimension; }
    public Set<ChunkCoordinate> memberChunks() { return Collections.unmodifiableSet(members.keySet()); }
    public int memberCount() { return members.size(); }
    public long firstSeen() { return firstSeen; }
    public long lastSeen() { return lastSeen; }

    public boolean containsChunk(ChunkCoordinate pos) {
        return members.containsKey(pos);
    }

    public boolean add(ChunkCoordinate pos, ScoredScanResult scored) {
        if (members.containsKey(pos)) return false;
        members.put(pos, scored);
        lastSeen = System.currentTimeMillis();
        return true;
    }

    public void absorb(EvidenceCluster other) {
        if (other == this) return;
        for (Map.Entry<ChunkCoordinate, ScoredScanResult> entry : other.members.entrySet()) {
            if (!members.containsKey(entry.getKey())) {
                members.put(entry.getKey(), entry.getValue());
            }
        }
        other.members.clear();
        lastSeen = Math.max(lastSeen, other.lastSeen);
    }

    public double totalScore() {
        double total = 0;
        for (ScoredScanResult r : members.values()) {
            total += r.finalScore();
        }
        return total;
    }

    public int totalRawCount() {
        int total = 0;
        for (ScoredScanResult r : members.values()) {
            total += r.rawTotal();
        }
        return total;
    }

    public int distinctTypes() {
        Set<String> all = new HashSet<>();
        for (ScoredScanResult r : members.values()) {
            all.addAll(r.activeCategories());
        }
        return all.size();
    }

    public double highestChunkScore() {
        double highest = 0;
        for (ScoredScanResult r : members.values()) {
            if (r.finalScore() > highest) highest = r.finalScore();
        }
        return highest;
    }

    public String centerBlockString() {
        if (members.isEmpty()) return "X 0 Z 0";
        double sumX = 0, sumZ = 0;
        for (ChunkCoordinate p : members.keySet()) {
            sumX += (double) p.x() * 16 + 8;
            sumZ += (double) p.z() * 16 + 8;
        }
        int bx = (int) Math.round(sumX / members.size());
        int bz = (int) Math.round(sumZ / members.size());
        return "X " + bx + " Z " + bz;
    }
}
