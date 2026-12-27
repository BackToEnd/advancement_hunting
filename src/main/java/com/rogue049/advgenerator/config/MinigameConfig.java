package com.rogue049.advgenerator.config;

import com.rogue049.advgenerator.server.Minigame;
import com.rogue049.advgenerator.server.Minigame.*;
import net.neoforged.neoforge.common.ModConfigSpec;

public class MinigameConfig {
    public static final ModConfigSpec CONFIG_SPEC;
    public static final ModConfigSpec.EnumValue<MinigameMode> DEFAULT_MODE;
    public static final ModConfigSpec.IntValue DEFAULT_START_COUNT;
    public static final ModConfigSpec.IntValue DEFAULT_ROOT_POINTS;
    public static final ModConfigSpec.IntValue DEFAULT_REGULAR_POINTS;
    public static final ModConfigSpec.IntValue DEFAULT_GOAL_POINTS;
    public static final ModConfigSpec.IntValue DEFAULT_CHALLENGE_POINTS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder
                .translation("advancementhunting.config.common.general")
                .push("general");
        DEFAULT_MODE = builder
                .comment("The default game mode when loading into a new world")
                .translation("advancementhunting.config.common.general.default_mode")
                .defineEnum("default_mode", MinigameMode.COMMAND);
        DEFAULT_START_COUNT = builder
                .comment("How many advancements are generated when a player joins the game")
                .translation("advancementhunting.config.common.general.default_start_count")
                .defineInRange("default_start_count", 10, 0, Integer.MAX_VALUE);
        builder.pop();
        builder
                .translation("advancementhunting.config.common.points")
                .push("points");
        DEFAULT_ROOT_POINTS = builder
                .comment("How many points the completion of root advancements awards")
                .translation("advancementhunting.config.common.points.root")
                .defineInRange("root", 0, 0, Integer.MAX_VALUE);
        DEFAULT_REGULAR_POINTS = builder
                .comment("How many points the completion of regular advancements awards")
                .translation("advancementhunting.config.common.points.regular")
                .defineInRange("regular", 1, 0, Integer.MAX_VALUE);
        DEFAULT_GOAL_POINTS = builder
                .comment("How many points the completion of goals awards")
                .translation("advancementhunting.config.common.points.goal")
                .defineInRange("goal", 5, 0, Integer.MAX_VALUE);
        DEFAULT_CHALLENGE_POINTS = builder
                .comment("How many points the completion of challenges awards")
                .translation("advancementhunting.config.common.points.challenge")
                .defineInRange("challenge", 10, 0, Integer.MAX_VALUE);
        builder.pop();

        CONFIG_SPEC = builder.build();
    }
}
