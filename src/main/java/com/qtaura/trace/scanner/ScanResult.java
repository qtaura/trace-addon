package com.qtaura.trace.scanner;

import net.minecraft.util.math.ChunkPos;

public record ScanResult(ChunkPos pos, String details, int total) {
    public String toChatString() {
        return "[" + pos.x + ", " + pos.z + "] " + details + " (Total: " + total + ")";
    }
}
