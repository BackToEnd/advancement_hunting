package com.rogue049.advgenerator.server;

import com.mojang.logging.LogUtils;
import com.rogue049.advgenerator.config.MinigameConfig;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

public class MinigameData extends SavedData {
    public static final Logger LOGGER = LogUtils.getLogger();
    private static final String MODE_KEY = "minigameMode";
    private static final String STARTING_COUNT_KEY = "minigameStartingCount";
    private static final String ROOT_REWARDS = "minigameRootPoints";
    private static final String REGULAR_REWARDS = "minigameRegularPoints";
    private static final String GOAL_REWARDS = "minigameGoalPoints";
    private static final String CHALLENGE_REWARDS = "minigameChallengePoints";
    public static final String DATA_KEY = "minigame";

    private Minigame.MinigameMode mode;
    private int startingCount;
    private int rootPointRewards;
    private int regularPointRewards;
    private int goalPointRewards;
    private int challengePointRewards;

    // Getters, Setters
    public void setMode(Minigame.MinigameMode mode) { this.mode = mode; }
    public Minigame.MinigameMode getMode() { return this.mode; }
    public void setStartingCount(int startingCount) { this.startingCount = startingCount; }
    public int getStartingCount() { return this.startingCount; }
    public void setRootRewards(int points) { this.rootPointRewards = points; }
    public int getRootRewards() { return this.rootPointRewards; }
    public void setRegularRewards(int points) { this.regularPointRewards = points; }
    public int getRegularRewards() { return this.regularPointRewards; }
    public void setGoalRewards(int points) { this.goalPointRewards = points; }
    public int getGoalRewards() { return this.goalPointRewards; }
    public void setChallengeRewards(int points) { this.challengePointRewards = points; }
    public int getChallengeRewards() { return this.challengePointRewards; }
    public void setAllRewards(Integer root, Integer regular, Integer goal, Integer challenge) {
        if (root != null) {
            setRootRewards(root);
        }
        if (regular != null) {
            setRegularRewards(regular);
        }
        if (goal != null) {
            setGoalRewards(goal);
        }
        if (challenge != null) {
            setChallengeRewards(challenge);
        }
    }

    public static MinigameData create() {
        LOGGER.info("Creating new advancement hunting data");
        MinigameData data = new MinigameData();
        data.mode = MinigameConfig.DEFAULT_MODE.get();
        data.startingCount = MinigameConfig.DEFAULT_START_COUNT.get();
        data.rootPointRewards = MinigameConfig.DEFAULT_ROOT_POINTS.get();
        data.regularPointRewards = MinigameConfig.DEFAULT_REGULAR_POINTS.get();
        data.goalPointRewards = MinigameConfig.DEFAULT_GOAL_POINTS.get();
        data.challengePointRewards = MinigameConfig.DEFAULT_CHALLENGE_POINTS.get();
        data.setDirty();
        return data;
    }

    public static MinigameData load(CompoundTag tag, HolderLookup.Provider lookupProvider) {
        LOGGER.info("Loading existing minigame data");
        MinigameData data = new MinigameData();
        data.mode = Minigame.MinigameMode.valueOf(tag.getString(MODE_KEY));
        data.startingCount = tag.getInt(STARTING_COUNT_KEY);
        data.rootPointRewards = tag.getInt(ROOT_REWARDS);
        data.regularPointRewards = tag.getInt(REGULAR_REWARDS);
        data.goalPointRewards = tag.getInt(GOAL_REWARDS);
        data.challengePointRewards = tag.getInt(CHALLENGE_REWARDS);
        return data;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag compoundTag, HolderLookup.@NotNull Provider provider) {
        LOGGER.debug("Saving minigame data");
        compoundTag.putString(MODE_KEY, this.mode.toString());
        compoundTag.putInt(STARTING_COUNT_KEY, this.startingCount);
        compoundTag.putInt(ROOT_REWARDS, this.rootPointRewards);
        compoundTag.putInt(REGULAR_REWARDS, this.regularPointRewards);
        compoundTag.putInt(GOAL_REWARDS, this.goalPointRewards);
        compoundTag.putInt(CHALLENGE_REWARDS, this.challengePointRewards);
        return compoundTag;
    }
}
