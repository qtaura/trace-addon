package com.qtaura.trace.scanner;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import java.util.ArrayList;
import java.util.List;

public class BlockCategories {
    public static List<BlockCategory> getAll() {
        List<BlockCategory> list = new ArrayList<>();

        list.add(new BlockCategory("chests", "Chests and trapped chests", true,
            List.of(Blocks.CHEST, Blocks.TRAPPED_CHEST)));
        list.add(new BlockCategory("barrels", "Barrels", true,
            List.of(Blocks.BARREL)));
        list.add(new BlockCategory("furnaces", "Furnaces", true,
            List.of(Blocks.FURNACE)));
        list.add(new BlockCategory("blast-furnaces", "Blast furnaces", true,
            List.of(Blocks.BLAST_FURNACE)));
        list.add(new BlockCategory("smokers", "Smokers", true,
            List.of(Blocks.SMOKER)));
        list.add(new BlockCategory("ender-chests", "Ender chests", true,
            List.of(Blocks.ENDER_CHEST)));
        list.add(new BlockCategory("shulker-boxes", "Shulker boxes of any color", true,
            List.of(Blocks.SHULKER_BOX, Blocks.WHITE_SHULKER_BOX, Blocks.ORANGE_SHULKER_BOX,
                Blocks.MAGENTA_SHULKER_BOX, Blocks.LIGHT_BLUE_SHULKER_BOX, Blocks.YELLOW_SHULKER_BOX,
                Blocks.LIME_SHULKER_BOX, Blocks.PINK_SHULKER_BOX, Blocks.GRAY_SHULKER_BOX,
                Blocks.LIGHT_GRAY_SHULKER_BOX, Blocks.CYAN_SHULKER_BOX, Blocks.PURPLE_SHULKER_BOX,
                Blocks.BLUE_SHULKER_BOX, Blocks.BROWN_SHULKER_BOX, Blocks.GREEN_SHULKER_BOX,
                Blocks.RED_SHULKER_BOX, Blocks.BLACK_SHULKER_BOX)));
        list.add(new BlockCategory("beacons", "Beacons", true,
            List.of(Blocks.BEACON)));
        list.add(new BlockCategory("hoppers", "Hoppers", true,
            List.of(Blocks.HOPPER)));
        list.add(new BlockCategory("dispensers", "Dispensers", true,
            List.of(Blocks.DISPENSER)));
        list.add(new BlockCategory("droppers", "Droppers", true,
            List.of(Blocks.DROPPER)));

        list.add(new BlockCategory("crafting-tables", "Crafting tables", false,
            List.of(Blocks.CRAFTING_TABLE)));
        list.add(new BlockCategory("observers", "Observers", false,
            List.of(Blocks.OBSERVER)));
        list.add(new BlockCategory("pistons", "Pistons and sticky pistons", false,
            List.of(Blocks.PISTON, Blocks.STICKY_PISTON)));
        list.add(new BlockCategory("nether-portals", "Nether portal blocks", false,
            List.of(Blocks.NETHER_PORTAL)));
        list.add(new BlockCategory("glass", "Glass, stained glass, and tinted glass", false,
            List.of(Blocks.GLASS, Blocks.TINTED_GLASS,
                Blocks.WHITE_STAINED_GLASS, Blocks.ORANGE_STAINED_GLASS, Blocks.MAGENTA_STAINED_GLASS,
                Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.YELLOW_STAINED_GLASS, Blocks.LIME_STAINED_GLASS,
                Blocks.PINK_STAINED_GLASS, Blocks.GRAY_STAINED_GLASS, Blocks.LIGHT_GRAY_STAINED_GLASS,
                Blocks.CYAN_STAINED_GLASS, Blocks.PURPLE_STAINED_GLASS, Blocks.BLUE_STAINED_GLASS,
                Blocks.BROWN_STAINED_GLASS, Blocks.GREEN_STAINED_GLASS, Blocks.RED_STAINED_GLASS,
                Blocks.BLACK_STAINED_GLASS)));
        list.add(new BlockCategory("sea-lanterns", "Sea lanterns", false,
            List.of(Blocks.SEA_LANTERN)));
        list.add(new BlockCategory("concrete", "Concrete of any color", false,
            List.of(Blocks.WHITE_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.MAGENTA_CONCRETE,
                Blocks.LIGHT_BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE,
                Blocks.PINK_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE,
                Blocks.CYAN_CONCRETE, Blocks.PURPLE_CONCRETE, Blocks.BLUE_CONCRETE,
                Blocks.BROWN_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.RED_CONCRETE,
                Blocks.BLACK_CONCRETE)));
        list.add(new BlockCategory("glazed-terracotta", "Glazed terracotta of any color", false,
            List.of(Blocks.WHITE_GLAZED_TERRACOTTA, Blocks.ORANGE_GLAZED_TERRACOTTA,
                Blocks.MAGENTA_GLAZED_TERRACOTTA, Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA,
                Blocks.YELLOW_GLAZED_TERRACOTTA, Blocks.LIME_GLAZED_TERRACOTTA,
                Blocks.PINK_GLAZED_TERRACOTTA, Blocks.GRAY_GLAZED_TERRACOTTA,
                Blocks.LIGHT_GRAY_GLAZED_TERRACOTTA, Blocks.CYAN_GLAZED_TERRACOTTA,
                Blocks.PURPLE_GLAZED_TERRACOTTA, Blocks.BLUE_GLAZED_TERRACOTTA,
                Blocks.BROWN_GLAZED_TERRACOTTA, Blocks.GREEN_GLAZED_TERRACOTTA,
                Blocks.RED_GLAZED_TERRACOTTA, Blocks.BLACK_GLAZED_TERRACOTTA)));
        list.add(new BlockCategory("quartz-blocks", "Quartz blocks, pillars, bricks, and chiseled variants", false,
            List.of(Blocks.QUARTZ_BLOCK, Blocks.QUARTZ_PILLAR, Blocks.QUARTZ_BRICKS,
                Blocks.CHISELED_QUARTZ_BLOCK, Blocks.SMOOTH_QUARTZ)));

        return list;
    }
}
