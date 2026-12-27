package com.rogue049.advgenerator.server;

import com.rogue049.advgenerator.AdvancementHunting;
import com.rogue049.advgenerator.util.AdvancementHelper;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import com.rogue049.advgenerator.attachments.AdvancementProgressAttachment.TaskProgress;
import org.slf4j.Logger;

import java.util.*;

public class Minigame {
    private static final Logger LOGGER = AdvancementHunting.LOGGER;
    public enum MinigameMode {
        COMMAND,
        DAILY,
        REPLACE
    }

    @SubscribeEvent
    public void playerCompletesAdvancement(AdvancementEvent.AdvancementEarnEvent event) {
        Player player = event.getEntity();
        AdvancementHolder advancement = event.getAdvancement();
        if (!(player instanceof ServerPlayer)) {
            return;
        }
        LOGGER.debug("Player {} completed an advancement", player.getDisplayName());
        ResourceLocation advId = advancement.id();
        MinigameHelper.updateIfActiveTask(player, advId);
    }

    // TODO: This does not yet account for players having advancements in their task list that were
    //  removed, only for those that were added.
    //  It also doesn't do that very well cuz it breaks player data, apparently
    @SubscribeEvent
    public void playerJoinsServer(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        MinecraftServer server = event.getEntity().getServer();
        if (server == null) {
            return;
        }
        int score = event.getEntity().getData(AdvancementHunting.SCORE.get());
        Map<ResourceLocation, TaskProgress> progress = new HashMap<>(
                event.getEntity().getData(AdvancementHunting.TASK_PROGRESS.get())
        );
        LOGGER.debug("Received player data with {} entries", progress.size());
        var advancements = server.getAdvancements().getAllAdvancements();
        LOGGER.debug("Received server-side advancement pool with {} entries", (long) advancements.size());
        advancements.forEach(a -> {
            ResourceLocation id = a.id();
            LOGGER.debug("Processing advancement {}", AdvancementHelper.getStringAdvId(id));
            String path = a.id().getPath();
            LOGGER.debug("Identified path {}", path);
            if (!path.startsWith("recipes/")) {
                progress.computeIfAbsent(id, ignored ->
                        TaskProgress.NOT_STARTED);
            }
        });
        player.setData(AdvancementHunting.TASK_PROGRESS.get(), progress);
        LOGGER.info("Created and/or validated {}'s minigame participation", player.getDisplayName());
    }
}
