package com.qtaura.trace.scanner;

import net.minecraft.block.Block;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import java.util.Map;

public record ScanResult(ChunkPos pos, RegistryKey<World> dimension, Map<Block, Integer> counts, int total) {

    public String briefDescription() {
        return "[" + pos.x + ", " + pos.z + "] " + total + " suspicious blocks";
    }
}
