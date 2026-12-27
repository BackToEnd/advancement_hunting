package com.rogue049.advgenerator.util;

import com.rogue049.advgenerator.AdvancementHunting;
import com.rogue049.advgenerator.server.MinigameData;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.Optional;

public class AdvancementHelper {
    private static final Logger LOGGER = AdvancementHunting.LOGGER;
    private AdvancementHelper() { }

    public static AdvancementHolder getAdvancementHolder(ResourceLocation advancementId, MinecraftServer server) {
        return server.getAdvancements().get(advancementId);
    }

    public static String getModName(ResourceLocation advancementId) {
        NeoForgePlatformHelper helper = AdvancementHunting.platformHelper;
        if (helper == null) {
            LOGGER.warn("Unable to fetch platform helper");
            return advancementId.getNamespace();
        }
        return helper.getModName(advancementId.getNamespace());
    }

    public static Integer getAdvancementPoints(ResourceLocation advancementId, MinecraftServer server) {
        MinigameData serverConfig = AdvancementHunting.data;
        if (serverConfig == null || server == null) {
            LOGGER.warn("Unable to fetch server config or received null-value server");
            return null;
        }
        AdvancementHolder holder = getAdvancementHolder(advancementId, server);
        if (holder == null) {
            LOGGER.warn("Unable to fetch advancement holder for ID {}", getStringAdvId(advancementId));
            return null;
        }
        if (holder.value().isRoot()) {
            return serverConfig.getRootRewards();
        }
        Optional<DisplayInfo> display = holder.value().display();
        if (display.isEmpty()) {
            LOGGER.warn("Advancement {} did not return a valid display", getStringAdvId(advancementId));
            return null;
        }
        return switch (display.get().getType()) {
            case TASK -> serverConfig.getRegularRewards();
            case GOAL -> serverConfig.getGoalRewards();
            case CHALLENGE -> serverConfig.getChallengeRewards();
        };
    }

    public static String getAdvancementName(ResourceLocation advancementId, @Nullable MinecraftServer server) {
        if (server == null) {
            LOGGER.warn("Received null server");
            return advancementId.getPath();
        }
        AdvancementHolder holder = getAdvancementHolder(advancementId, server);
        if (holder == null) {
            LOGGER.warn("Unable to get holder of advancement {}", getStringAdvId(advancementId));
            return advancementId.toString();
        }
        Optional<DisplayInfo> info = holder.value().display();
        if (info.isEmpty()) {
            LOGGER.warn("Unable to get display info of advancement {}", getStringAdvId(advancementId));
            return advancementId.toString();
        }
        return info.get().getTitle().getString();
    }

    public static String getStringAdvId(ResourceLocation advancementId) {
        return advancementId.getNamespace() + ':' + advancementId.getPath();
    }
}
