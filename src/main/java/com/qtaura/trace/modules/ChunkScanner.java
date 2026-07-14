package com.qtaura.trace.modules;

import com.qtaura.trace.Trace;
import com.qtaura.trace.scanner.ScanResult;
import meteordevelopment.meteorclient.events.world.ChunkDataEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

import java.util.*;

public class ChunkScanner extends Module {
    private record DimensionChunkKey(RegistryKey<World> dimension, int x, int z) {}

    private final Set<DimensionChunkKey> scannedChunks = new HashSet<>();

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgBlocks = settings.createGroup("Blocks");

    private final Setting<Integer> minTotal = sgGeneral.add(new IntSetting.Builder()
        .name("min-total")
        .description("Minimum total suspicious blocks before printing a result")
        .defaultValue(5)
        .range(0, 1000)
        .sliderRange(0, 100)
        .build()
    );

    private final Setting<Boolean> debug = sgGeneral.add(new BoolSetting.Builder()
        .name("debug")
        .description("Prints scan timing and chunk scan statistics")
        .defaultValue(false)
        .build()
    );

    private static class BlockCategory {
        final String name;
        final String description;
        final boolean isBlockEntity;
        final List<Block> blocks;
        Setting<Boolean> toggle;

        BlockCategory(String name, String description, boolean isBlockEntity, List<Block> blocks) {
            this.name = name;
            this.description = description;
            this.isBlockEntity = isBlockEntity;
            this.blocks = blocks;
        }
    }

    private final List<BlockCategory> blockCategories;
    private final Set<Block> activeBlockEntityBlocks = new HashSet<>();
    private final Set<Block> activeNonBEBlocks = new HashSet<>();

    public ChunkScanner() {
        super(Trace.CATEGORY, "chunk-scanner", "Scans loaded chunks for suspicious player-placed blocks.");

        blockCategories = createBlockCategories();
        for (BlockCategory cat : blockCategories) {
            cat.toggle = sgBlocks.add(new BoolSetting.Builder()
                .name(cat.name)
                .description(cat.description)
                .defaultValue(true)
                .build()
            );
        }
    }

    private static List<BlockCategory> createBlockCategories() {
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

    @Override
    public void onActivate() {
        scannedChunks.clear();
    }

    private void rebuildActiveBlocks() {
        activeBlockEntityBlocks.clear();
        activeNonBEBlocks.clear();
        for (BlockCategory cat : blockCategories) {
            if (cat.toggle.get()) {
                Set<Block> target = cat.isBlockEntity ? activeBlockEntityBlocks : activeNonBEBlocks;
                target.addAll(cat.blocks);
            }
        }
    }

    private static String getBlockDisplayName(Block block) {
        Identifier id = Registries.BLOCK.getId(block);
        if (id == null) return "unknown";
        String path = id.getPath();
        return path.replace('_', ' ');
    }

    @EventHandler
    private void onChunkData(ChunkDataEvent event) {
        WorldChunk chunk = event.chunk();
        World world = chunk.getWorld();

        DimensionChunkKey key = new DimensionChunkKey(
            world.getRegistryKey(), chunk.getPos().x, chunk.getPos().z
        );

        if (!scannedChunks.add(key)) return;

        rebuildActiveBlocks();

        long start = debug.get() ? System.nanoTime() : 0;

        ScanResult result = scanChunk(chunk);

        if (debug.get()) {
            long elapsedMs = (System.nanoTime() - start) / 1_000_000;
            info("Scanned chunk [%d,%d] in %dms — %d suspicious blocks".formatted(
                key.x(), key.z(), elapsedMs, result.total()));
        }

        if (result.total() >= minTotal.get()) {
            info(result.toChatString());
        }
    }

    private ScanResult scanChunk(WorldChunk chunk) {
        Map<Block, Integer> counts = new LinkedHashMap<>();
        int total = 0;

        for (BlockEntity be : chunk.getBlockEntities().values()) {
            Block block = be.getCachedState().getBlock();
            if (activeBlockEntityBlocks.contains(block)) {
                counts.merge(block, 1, Integer::sum);
                total++;
            }
        }

        if (!activeNonBEBlocks.isEmpty()) {
            ChunkSection[] sections = chunk.getSectionArray();
            for (ChunkSection section : sections) {
                if (section == null) continue;
                for (int x = 0; x < 16; x++) {
                    for (int y = 0; y < 16; y++) {
                        for (int z = 0; z < 16; z++) {
                            BlockState state = section.getBlockState(x, y, z);
                            if (state.isAir()) continue;
                            Block block = state.getBlock();
                            if (activeNonBEBlocks.contains(block)) {
                                counts.merge(block, 1, Integer::sum);
                                total++;
                            }
                        }
                    }
                }
            }
        }

        return new ScanResult(chunk.getPos(), buildDetailsString(counts), total);
    }

    private static String buildDetailsString(Map<Block, Integer> counts) {
        if (counts.isEmpty()) return "none";

        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Map.Entry<Block, Integer> entry : counts.entrySet()) {
            if (entry.getValue() <= 0) continue;
            if (!first) sb.append(", ");
            sb.append(getBlockDisplayName(entry.getKey())).append(": ").append(entry.getValue());
            first = false;
        }
        return sb.toString();
    }
}
