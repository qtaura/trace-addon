package com.qtaura.trace.scanner;

import net.minecraft.block.Block;
import java.util.List;

public class BlockCategory {
    private final String name;
    private final String description;
    private final boolean isBlockEntity;
    private final List<Block> blocks;

    public BlockCategory(String name, String description, boolean isBlockEntity, List<Block> blocks) {
        this.name = name;
        this.description = description;
        this.isBlockEntity = isBlockEntity;
        this.blocks = blocks;
    }

    public String name() { return name; }
    public String description() { return description; }
    public boolean isBlockEntity() { return isBlockEntity; }
    public List<Block> blocks() { return blocks; }
}
