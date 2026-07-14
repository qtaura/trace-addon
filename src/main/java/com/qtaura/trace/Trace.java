package com.qtaura.trace;

import com.qtaura.trace.candidate.CandidateManager;
import com.qtaura.trace.candidate.CandidateRanker;
import com.qtaura.trace.commands.TraceCommand;
import com.qtaura.trace.modules.ChunkScanner;
import com.mojang.logging.LogUtils;
import meteordevelopment.meteorclient.addons.GithubRepo;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.commands.Commands;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Modules;
import org.slf4j.Logger;

public class Trace extends MeteorAddon {
    public static final Logger LOG = LogUtils.getLogger();
    public static final Category CATEGORY = new Category("Trace");
    public static final CandidateManager CANDIDATE_MANAGER = new CandidateManager();
    public static final CandidateRanker CANDIDATE_RANKER = new CandidateRanker();

    @Override
    public void onInitialize() {
        LOG.info("Initializing Trace");
        Modules.get().add(new ChunkScanner());
        Commands.add(new TraceCommand(CANDIDATE_MANAGER, CANDIDATE_RANKER));
    }

    @Override
    public void onRegisterCategories() {
        Modules.registerCategory(CATEGORY);
    }

    @Override
    public String getPackage() {
        return "com.qtaura.trace";
    }

    @Override
    public GithubRepo getRepo() {
        return new GithubRepo("qtaura", "trace-addon");
    }
}
