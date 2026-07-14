package com.qtaura.trace.modules;

import com.qtaura.trace.Trace;
import com.qtaura.trace.candidate.CandidateManager;
import com.qtaura.trace.candidate.CandidateRanker;
import com.qtaura.trace.candidate.ClusterCandidateUpdate;
import com.qtaura.trace.cluster.ChunkCoordinate;
import com.qtaura.trace.cluster.ClusterDetector;
import com.qtaura.trace.cluster.EvidenceCluster;
import com.qtaura.trace.cluster.ProcessResult;
import com.qtaura.trace.cluster.ThreatLevel;
import com.qtaura.trace.scanner.*;
import meteordevelopment.meteorclient.events.world.ChunkDataEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.registry.RegistryKey;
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
    private final SettingGroup sgScoring = settings.createGroup("Scoring");
    private final SettingGroup sgCluster = settings.createGroup("Cluster");
    private final SettingGroup sgCandidate = settings.createGroup("Candidate");
    private final SettingGroup sgDebug = settings.createGroup("Debug");

    private final List<BlockCategory> blockCategories;
    private final Map<String, Setting<Boolean>> blockToggles = new LinkedHashMap<>();
    private final Set<Block> activeBlockEntityBlocks = new HashSet<>();
    private final Set<Block> activeNonBEBlocks = new HashSet<>();

    private final EvidenceScorer scorer;
    private final ClusterDetector detector = new ClusterDetector();

    private final Setting<Integer> clusterRadius;
    private final Setting<Double> thresholdLow;
    private final Setting<Double> thresholdMedium;
    private final Setting<Double> thresholdHigh;
    private final Setting<Double> thresholdExtreme;
    private final Setting<ThreatLevel> reportMinimum;

    private final Setting<ThreatLevel> candidateMinimumLevel;
    private final Setting<Double> rankingScoreMultiplier;
    private final Setting<Double> rankingDiversityPoints;
    private final Setting<Double> rankingChunkPoints;
    private final Setting<Double> rankingDistancePenalty;
    private final Setting<Double> rankingCrossDimensionPenalty;
    private final Setting<Integer> candidateDisplayLimit;

    private final Setting<Boolean> debugSuspicious;
    private final Setting<Boolean> debugClusters;
    private final Setting<Boolean> debugTiming;
    private final Setting<Boolean> debugCandidates;

    public ChunkScanner() {
        super(Trace.CATEGORY, "chunk-scanner", "Scans loaded chunks for suspicious player-placed blocks. Passes results through evidence scoring, spatial cluster detection, and candidate investigation tracking.");

        blockCategories = BlockCategories.getAll();
        for (BlockCategory cat : blockCategories) {
            blockToggles.put(cat.name(), sgBlocks.add(new BoolSetting.Builder()
                .name(cat.name())
                .description(cat.description())
                .defaultValue(true)
                .build()
            ));
        }

        scorer = new EvidenceScorer(sgScoring, blockCategories);

        clusterRadius = sgCluster.add(new IntSetting.Builder()
            .name("cluster-radius")
            .description("Maximum Chebyshev chunk distance for grouping into one cluster")
            .defaultValue(2)
            .range(1, 10)
            .sliderRange(1, 8)
            .build()
        );
        thresholdLow = sgCluster.add(new DoubleSetting.Builder()
            .name("threshold-low")
            .description("Minimum combined cluster score for LOW classification")
            .defaultValue(25)
            .range(0, 10000)
            .build()
        );
        thresholdMedium = sgCluster.add(new DoubleSetting.Builder()
            .name("threshold-medium")
            .description("Minimum combined cluster score for MEDIUM classification")
            .defaultValue(100)
            .range(0, 10000)
            .build()
        );
        thresholdHigh = sgCluster.add(new DoubleSetting.Builder()
            .name("threshold-high")
            .description("Minimum combined cluster score for HIGH classification")
            .defaultValue(500)
            .range(0, 10000)
            .build()
        );
        thresholdExtreme = sgCluster.add(new DoubleSetting.Builder()
            .name("threshold-extreme")
            .description("Minimum combined cluster score for EXTREME classification")
            .defaultValue(1500)
            .range(0, 10000)
            .build()
        );
        reportMinimum = sgCluster.add(new EnumSetting.Builder<ThreatLevel>()
            .name("report-minimum")
            .description("Minimum cluster classification to produce a chat detection")
            .defaultValue(ThreatLevel.MEDIUM)
            .build()
        );

        candidateMinimumLevel = sgCandidate.add(new EnumSetting.Builder<ThreatLevel>()
            .name("candidate-minimum-level")
            .description("Minimum threat level to create an investigation candidate")
            .defaultValue(ThreatLevel.MEDIUM)
            .build()
        );
        rankingScoreMultiplier = sgCandidate.add(new DoubleSetting.Builder()
            .name("ranking-score-multiplier")
            .description("Evidence score multiplier in priority formula")
            .defaultValue(1.0)
            .range(0.0, 100.0)
            .build()
        );
        rankingDiversityPoints = sgCandidate.add(new DoubleSetting.Builder()
            .name("ranking-diversity-points")
            .description("Priority points per evidence type")
            .defaultValue(25.0)
            .range(0.0, 500.0)
            .build()
        );
        rankingChunkPoints = sgCandidate.add(new DoubleSetting.Builder()
            .name("ranking-chunk-points")
            .description("Priority points per evidence-bearing chunk")
            .defaultValue(10.0)
            .range(0.0, 500.0)
            .build()
        );
        rankingDistancePenalty = sgCandidate.add(new DoubleSetting.Builder()
            .name("ranking-distance-penalty")
            .description("Priority penalty per 1000 blocks distance")
            .defaultValue(5.0)
            .range(0.0, 500.0)
            .build()
        );
        rankingCrossDimensionPenalty = sgCandidate.add(new DoubleSetting.Builder()
            .name("ranking-cross-dimension-penalty")
            .description("Flat priority penalty for cross-dimension candidates")
            .defaultValue(200.0)
            .range(0.0, 10000.0)
            .build()
        );
        candidateDisplayLimit = sgCandidate.add(new IntSetting.Builder()
            .name("candidate-display-limit")
            .description("Default max candidates shown in .trace candidates")
            .defaultValue(10)
            .range(1, 100)
            .build()
        );

        debugSuspicious = sgDebug.add(new BoolSetting.Builder()
            .name("debug-suspicious")
            .description("Print details for chunks containing suspicious blocks")
            .defaultValue(false)
            .build()
        );
        debugClusters = sgDebug.add(new BoolSetting.Builder()
            .name("debug-clusters")
            .description("Print cluster creation, update, and merge events")
            .defaultValue(false)
            .build()
        );
        debugTiming = sgDebug.add(new BoolSetting.Builder()
            .name("debug-timing")
            .description("Print per-chunk scan timing in milliseconds")
            .defaultValue(false)
            .build()
        );
        debugCandidates = sgDebug.add(new BoolSetting.Builder()
            .name("debug-candidates")
            .description("Print candidate creation, upgrade, merge, and state transition events")
            .defaultValue(false)
            .build()
        );
    }

    @Override
    public void onActivate() {
        scannedChunks.clear();
        detector.reset();
        Trace.CANDIDATE_MANAGER.reset();
    }

    private void rebuildActiveBlocks() {
        activeBlockEntityBlocks.clear();
        activeNonBEBlocks.clear();
        for (BlockCategory cat : blockCategories) {
            if (blockToggles.get(cat.name()).get()) {
                Set<Block> target = cat.isBlockEntity() ? activeBlockEntityBlocks : activeNonBEBlocks;
                target.addAll(cat.blocks());
            }
        }
    }

    private void configureCandidateSystem() {
        Trace.CANDIDATE_MANAGER.configure(
            candidateMinimumLevel.get().ordinal(),
            thresholdLow.get(), thresholdMedium.get(),
            thresholdHigh.get(), thresholdExtreme.get()
        );
        Trace.CANDIDATE_RANKER.configure(
            rankingScoreMultiplier.get(),
            rankingDiversityPoints.get(),
            rankingChunkPoints.get(),
            rankingDistancePenalty.get(),
            rankingCrossDimensionPenalty.get()
        );
    }

    @EventHandler
    private void onChunkData(ChunkDataEvent event) {
        WorldChunk chunk = event.chunk();
        World world = chunk.getWorld();
        RegistryKey<World> dim = world.getRegistryKey();

        DimensionChunkKey key = new DimensionChunkKey(dim, chunk.getPos().x, chunk.getPos().z);
        if (!scannedChunks.add(key)) return;

        rebuildActiveBlocks();
        scorer.rebuild();

        detector.configure(
            clusterRadius.get(),
            thresholdLow.get(), thresholdMedium.get(),
            thresholdHigh.get(), thresholdExtreme.get()
        );
        configureCandidateSystem();

        long start = debugTiming.get() ? System.nanoTime() : 0;

        ScanResult raw = scanChunk(chunk, dim);
        ScoredScanResult scored = scorer.score(raw);
        ChunkCoordinate coord = new ChunkCoordinate(raw.pos().x, raw.pos().z);
        String dimId = dim.getValue().toString();

        ProcessResult result = null;
        if (!scored.activeCategories().isEmpty() && scored.finalScore() > 0) {
            result = detector.process(coord, dimId, scored);
        }

        if (debugTiming.get()) {
            long elapsedMs = (System.nanoTime() - start) / 1_000_000;
            info("Scanned chunk [%d,%d] in %dms — raw: %d, score: %.1f".formatted(
                raw.pos().x, raw.pos().z, elapsedMs, raw.total(), scored.finalScore()));
        }

        if (debugSuspicious.get() && raw.total() > 0) {
            info("Suspicious chunk [%d,%d] — blocks: %d, score: %.1f, types: %d, block coords: X %d Z %d".formatted(
                raw.pos().x, raw.pos().z, raw.total(), scored.finalScore(),
                scored.distinctTypes(),
                raw.pos().x * 16 + 8, raw.pos().z * 16 + 8));
        }

        if (debugClusters.get() && result != null) {
            EvidenceCluster c = result.cluster();
            if (result.isNewCluster()) {
                info("New cluster created — chunk [%d,%d], score: %.1f, level: %s".formatted(
                    raw.pos().x, raw.pos().z, scored.finalScore(), result.newLevel()));
            } else if (result.mergedCount() > 0) {
                info("Clusters merged — %d clusters merged at chunk [%d,%d], now %d chunks, score: %.1f".formatted(
                    result.mergedCount() + 1, raw.pos().x, raw.pos().z,
                    c.memberCount(), c.totalScore()));
            }
        }

        if (result != null && result.isEscalation() && result.newLevel().ordinal() >= reportMinimum.get().ordinal()) {
            EvidenceCluster c = result.cluster();
            info("%s evidence cluster near %s — score: %.1f, %d chunks, %d evidence types".formatted(
                result.newLevel().name(), c.centerBlockString(),
                c.totalScore(), c.memberCount(), c.distinctTypes()));
        }

        if (result != null) {
            CandidateManager manager = Trace.CANDIDATE_MANAGER;
            ClusterCandidateUpdate candidateUpdate = manager.onClusterUpdated(result);

            if (debugCandidates.get()) {
                switch (candidateUpdate.action()) {
                    case CREATED -> {
                        var cand = candidateUpdate.candidate();
                        info("Candidate #%d created — %s, score %.1f, X %d Z %d".formatted(
                            cand.id(), candidateUpdate.currentLevel().name(),
                            cand.evidenceScore(), cand.centerBlockX(), cand.centerBlockZ()));
                    }
                    case UPDATED -> {
                        if (candidateUpdate.levelUpgraded()) {
                            var cand = candidateUpdate.candidate();
                            info("Candidate #%d upgraded %s → %s".formatted(
                                cand.id(), candidateUpdate.previousLevel().name(), candidateUpdate.currentLevel().name()));
                        }
                    }
                    case MERGED -> {
                        var cand = candidateUpdate.candidate();
                        String absorbed = candidateUpdate.absorbedCandidateIds().stream()
                            .map(String::valueOf).reduce((a, b) -> a + ", #" + b)
                            .map(s -> "#" + s).orElse("");
                        info("Candidates %s and #%d merged — keeping #%d".formatted(
                            absorbed, cand.id(), cand.id()));
                        if (candidateUpdate.levelUpgraded()) {
                            info("Candidate #%d upgraded %s → %s".formatted(
                                cand.id(), candidateUpdate.previousLevel().name(), candidateUpdate.currentLevel().name()));
                        }
                    }
                }
            }
        }
    }

    private ScanResult scanChunk(WorldChunk chunk, RegistryKey<World> dimension) {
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

        return new ScanResult(chunk.getPos(), dimension, counts, total);
    }
}
