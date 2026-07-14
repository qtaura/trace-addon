package com.qtaura.trace.commands;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.qtaura.trace.candidate.CandidateManager;
import com.qtaura.trace.candidate.CandidateRanker;
import com.qtaura.trace.candidate.InvestigationCandidate;
import com.qtaura.trace.candidate.InvestigationState;
import com.qtaura.trace.candidate.StateTransitionResult;
import meteordevelopment.meteorclient.commands.Command;
import net.minecraft.command.CommandSource;

import java.util.List;

public class TraceCommand extends Command {
    private final CandidateManager manager;
    private final CandidateRanker ranker;

    public TraceCommand(CandidateManager manager, CandidateRanker ranker) {
        super("trace", "Trace investigation commands");
        this.manager = manager;
        this.ranker = ranker;
    }

    @Override
    public void build(LiteralArgumentBuilder<CommandSource> builder) {
        builder.then(literal("candidates")
            .executes(ctx -> listCandidates(10))
            .then(argument("limit", IntegerArgumentType.integer(1, 100))
                .executes(ctx -> listCandidates(IntegerArgumentType.getInteger(ctx, "limit"))))
        );

        builder.then(literal("candidate")
            .then(argument("id", IntegerArgumentType.integer(1))
                .executes(ctx -> showCandidate(IntegerArgumentType.getInteger(ctx, "id"))))
        );

        builder.then(literal("investigate")
            .then(argument("id", IntegerArgumentType.integer(1))
                .executes(ctx -> transitionCandidate(IntegerArgumentType.getInteger(ctx, "id"), InvestigationState.INVESTIGATING)))
        );

        builder.then(literal("confirm")
            .then(argument("id", IntegerArgumentType.integer(1))
                .executes(ctx -> transitionCandidate(IntegerArgumentType.getInteger(ctx, "id"), InvestigationState.CONFIRMED)))
        );

        builder.then(literal("ignore")
            .then(argument("id", IntegerArgumentType.integer(1))
                .executes(ctx -> transitionCandidate(IntegerArgumentType.getInteger(ctx, "id"), InvestigationState.IGNORED)))
        );

        builder.then(literal("reset")
            .then(argument("id", IntegerArgumentType.integer(1))
                .executes(ctx -> transitionCandidate(IntegerArgumentType.getInteger(ctx, "id"), InvestigationState.NEW)))
        );

        builder.executes(ctx -> {
            info("Usage: .trace <candidates|candidate|investigate|confirm|ignore|reset>");
            return SINGLE_SUCCESS;
        });
    }

    private int listCandidates(int limit) {
        if (mc.player == null) return SINGLE_SUCCESS;

        int px = mc.player.getBlockPos().getX();
        int pz = mc.player.getBlockPos().getZ();
        String playerDim = mc.world.getRegistryKey().getValue().toString();

        List<InvestigationCandidate> sorted = manager.getCandidatesSortedByPriority(ranker, px, pz, playerDim);
        if (sorted.isEmpty()) {
            info("No active candidates.");
            return SINGLE_SUCCESS;
        }

        int count = Math.min(limit, sorted.size());
        info("Candidates (top %d of %d):", count, sorted.size());
        for (int i = 0; i < count; i++) {
            InvestigationCandidate c = sorted.get(i);
            double priority = ranker.computePriority(c, px, pz, playerDim);
            String dim = c.dimension().equals(playerDim) ? "" : " [" + c.dimension() + "]";
            info("#%d %s prio:%.0f score:%.1f X %d Z %d %d blocks %d chunks %d types%s",
                c.id(), c.state().name(), priority, c.evidenceScore(),
                c.centerBlockX(), c.centerBlockZ(),
                c.rawBlockCount(), c.chunkCount(), c.evidenceTypeCount(), dim);
        }
        return SINGLE_SUCCESS;
    }

    private int showCandidate(int id) {
        InvestigationCandidate c = manager.getCandidate(id);
        if (c == null) {
            error("No candidate with ID #%d.", id);
            return SINGLE_SUCCESS;
        }

        if (mc.player == null) {
            info("(no player position available)");
            info("Candidate #%d:", id);
        } else {
            int px = mc.player.getBlockPos().getX();
            int pz = mc.player.getBlockPos().getZ();
            String playerDim = mc.world.getRegistryKey().getValue().toString();
            double priority = ranker.computePriority(c, px, pz, playerDim);

            String distInfo;
            if (c.dimension().equals(playerDim)) {
                double dx = c.centerBlockX() - px;
                double dz = c.centerBlockZ() - pz;
                long dist = Math.round(Math.sqrt(dx * dx + dz * dz));
                distInfo = dist + " blocks";
            } else {
                distInfo = "cross-dimension";
            }

            info("Candidate #%d — priority: %.0f, distance: %s", id, priority, distInfo);
        }

        info("  State: %s", c.state().name());
        info("  Threat: %s (score: %.1f)", c.threatLevel().name(), c.evidenceScore());
        info("  Raw blocks: %d, Chunks: %d, Types: %d", c.rawBlockCount(), c.chunkCount(), c.evidenceTypeCount());
        info("  Center: X %d Z %d", c.centerBlockX(), c.centerBlockZ());
        info("  Dimension: %s", c.dimension());
        return SINGLE_SUCCESS;
    }

    private int transitionCandidate(int id, InvestigationState newState) {
        StateTransitionResult result = manager.transitionTo(id, newState);
        switch (result.status()) {
            case NOT_FOUND -> error("No candidate with ID #%d.", id);
            case NO_CHANGE -> info("Candidate #%d is already %s.", id, newState.name());
            case SUCCESS -> {
                if (result.demotedCandidateId() >= 0) {
                    info("Candidate #%d %s → %s (demoted #%d).", id, result.oldState().name(), result.newState().name(), result.demotedCandidateId());
                } else {
                    info("Candidate #%d %s → %s.", id, result.oldState().name(), result.newState().name());
                }
            }
        }
        return SINGLE_SUCCESS;
    }
}
