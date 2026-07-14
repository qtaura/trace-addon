package com.qtaura.trace.scanner;

import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import net.minecraft.block.Block;
import java.util.*;

public class EvidenceScorer {
    private final Map<String, Setting<Double>> weightSettings = new LinkedHashMap<>();
    private final Map<Block, Double> blockWeights = new HashMap<>();
    private final Map<Block, String> blockCategories = new HashMap<>();
    private final Setting<Double> bonusTier2;
    private final Setting<Double> bonusTier3;
    private final Setting<Double> bonusTier4;
    private final Setting<Double> bonusTier5;
    private final List<BlockCategory> categories;

    public EvidenceScorer(SettingGroup sg, List<BlockCategory> categories) {
        this.categories = categories;
        for (BlockCategory cat : categories) {
            weightSettings.put(cat.name(), sg.add(new DoubleSetting.Builder()
                .name("weight-" + cat.name())
                .description("Evidence weight for " + cat.description())
                .defaultValue(defaultWeight(cat.name()))
                .range(0.0, 200.0)
                .sliderRange(0.0, 50.0)
                .build()
            ));
        }
        bonusTier2 = sg.add(new DoubleSetting.Builder()
            .name("diversity-bonus-tier-2")
            .description("Score bonus when 2 distinct evidence types are present")
            .defaultValue(0.05)
            .range(0.0, 1.0)
            .build()
        );
        bonusTier3 = sg.add(new DoubleSetting.Builder()
            .name("diversity-bonus-tier-3")
            .description("Score bonus when 3 distinct evidence types are present")
            .defaultValue(0.10)
            .range(0.0, 1.0)
            .build()
        );
        bonusTier4 = sg.add(new DoubleSetting.Builder()
            .name("diversity-bonus-tier-4")
            .description("Score bonus when 4 distinct evidence types are present")
            .defaultValue(0.15)
            .range(0.0, 1.0)
            .build()
        );
        bonusTier5 = sg.add(new DoubleSetting.Builder()
            .name("diversity-bonus-tier-5")
            .description("Score bonus when 5 or more distinct evidence types are present")
            .defaultValue(0.20)
            .range(0.0, 1.0)
            .build()
        );
        rebuild();
    }

    public void rebuild() {
        blockWeights.clear();
        blockCategories.clear();
        for (BlockCategory cat : categories) {
            double weight = weightSettings.get(cat.name()).get();
            for (Block block : cat.blocks()) {
                blockWeights.put(block, weight);
                blockCategories.put(block, cat.name());
            }
        }
    }

    public ScoredScanResult score(ScanResult result) {
        double weightedScore = 0;
        Set<String> activeCats = new HashSet<>();

        for (Map.Entry<Block, Integer> entry : result.counts().entrySet()) {
            Block block = entry.getKey();
            int count = entry.getValue();
            if (count <= 0) continue;
            Double weight = blockWeights.get(block);
            if (weight != null) {
                weightedScore += count * weight;
                String catName = blockCategories.get(block);
                if (catName != null) activeCats.add(catName);
            }
        }

        int distinctTypes = activeCats.size();
        double bonusPercent = diversityBonus(distinctTypes);
        double bonusAdded = weightedScore * bonusPercent;

        return new ScoredScanResult(result, weightedScore, bonusAdded, activeCats);
    }

    private double diversityBonus(int types) {
        if (types >= 5) return bonusTier5.get();
        if (types == 4) return bonusTier4.get();
        if (types == 3) return bonusTier3.get();
        if (types == 2) return bonusTier2.get();
        return 0.0;
    }

    static double diversityBonusStatic(int types, double t2, double t3, double t4, double t5) {
        if (types >= 5) return t5;
        if (types == 4) return t4;
        if (types == 3) return t3;
        if (types == 2) return t2;
        return 0.0;
    }

    static double defaultWeight(String name) {
        return switch (name) {
            case "shulker-boxes", "beacons" -> 20.0;
            case "ender-chests" -> 12.0;
            case "chests" -> 5.0;
            case "barrels", "hoppers" -> 4.0;
            case "blast-furnaces", "dispensers", "droppers", "observers", "pistons", "nether-portals" -> 3.0;
            case "furnaces", "smokers", "crafting-tables" -> 2.0;
            case "sea-lanterns" -> 1.0;
            case "glazed-terracotta" -> 0.2;
            case "glass", "concrete", "quartz-blocks" -> 0.15;
            default -> 1.0;
        };
    }
}
