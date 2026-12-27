package com.rogue049.advgenerator.server;

import com.rogue049.advgenerator.AdvancementHunting;
import com.rogue049.advgenerator.attachments.AdvancementProgressAttachment.TaskProgress;
import com.rogue049.advgenerator.config.MinigameConfig;
import com.rogue049.advgenerator.util.AdvancementHelper;
import com.rogue049.advgenerator.util.NeoForgePlatformHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class MinigameHelper {
    private static final Logger LOGGER = AdvancementHunting.LOGGER;
    private MinigameHelper() { }

    public static enum ParticipationStatus {
        FAKE,
        UNSTARTED,
        PARTICIPANT,
        WINNER,
        ERROR
    }

    public static void updatePlayerProgress(Player player, Map<ResourceLocation, TaskProgress> progress) {
        if (!isServerPlayer(player)) {
            LOGGER.warn("Unable to update player progress of non-server player");
            return;
        }
        player.setData(AdvancementHunting.TASK_PROGRESS.get(), progress);
    }

    public static void updatePlayerProgress(Player player, ResourceLocation advancementId, TaskProgress progress) {
        Map<ResourceLocation, TaskProgress> playerProgress = new HashMap<>(getPlayerProgress(player));
        playerProgress.put(advancementId, progress);
        updatePlayerProgress(player, playerProgress);
    }

    public static void updatePlayerScore(Player player, int score) {
        if (!isServerPlayer(player)) {
            LOGGER.warn("Unable to update score of non-server player");
            return;
        }
        player.setData(AdvancementHunting.SCORE.get(), score);
    }

    public static void incrementPlayerScoreBy(Player player, int points) {
        if (!isServerPlayer(player)) {
            LOGGER.warn("Unable to update score of non-server player");
            return;
        }
        int currentScore = player.getData(AdvancementHunting.SCORE.get());
        updatePlayerScore(player, currentScore + points);
    }

    public static void updateIfActiveTask(Player player, ResourceLocation advancementId) {
        List<ResourceLocation> assignedTasks = getAssignedTasks(player);
        if (assignedTasks == null) {
            LOGGER.warn("Unable to fetch assigned tasks of player");
            return;
        }
        if (assignedTasks.contains(advancementId)) {
            NeoForgePlatformHelper helper = AdvancementHunting.platformHelper;
            updatePlayerProgress(player, advancementId, TaskProgress.COMPLETED);
            Integer scoreIncrement = AdvancementHelper.getAdvancementPoints(advancementId, player.getServer());
            if (scoreIncrement == null) {
                LOGGER.warn("Unable to fetch amount of points granted by advancement {}", AdvancementHelper.getStringAdvId(advancementId));
                        return;
            }
            incrementPlayerScoreBy(player, scoreIncrement);
            if (helper != null) {
                player.sendSystemMessage(Component.literal("You've completed the advancement ")
                        .append(Component.literal("[")
                                .append(helper.getModName(advancementId.getNamespace()))
                                .append("] ")
                                .append(AdvancementHelper.getAdvancementName(advancementId, player.getServer()))
                        ).withStyle(ChatFormatting.GREEN)
                        .append(" and received ")
                        .append(
                                Component.literal(String.valueOf(scoreIncrement)).withStyle(ChatFormatting.GOLD)
                        )
                        .append(" points (total points: ")
                        .append(
                                Component.literal(String.valueOf(player.getData(AdvancementHunting.SCORE.get()))).withStyle(ChatFormatting.GOLD)
                        )
                        .append(")")
                );
            } else {
                player.sendSystemMessage(Component.literal("You've completed an advancement and received ")
                        .append(
                                Component.literal(String.valueOf(scoreIncrement)).withStyle(ChatFormatting.GOLD)
                        )
                        .append(" points (total points: ")
                        .append(
                                Component.literal(String.valueOf(player.getData(AdvancementHunting.SCORE.get()))).withStyle(ChatFormatting.GOLD)
                        )
                        .append(")")
                );
            }
            onAdvancementCompletion(player);
        }
    }

    public static Map<ResourceLocation, TaskProgress> getPlayerProgress(Player player) {
        return player.getData(AdvancementHunting.TASK_PROGRESS.get());
    }

    public static Integer getPlayerScore(Player player) {
        if (!isServerPlayer(player)) {
            LOGGER.warn("Unable to get score of non-server player");
            return null;
        }
        return player.getData(AdvancementHunting.SCORE.get());
    }

    public static boolean canStartGame(Player player) {
        Map<ResourceLocation, TaskProgress> tasks = getPlayerProgress(player);
        List<ResourceLocation> assignedTasks = getAssignedTasks(player);
        List<ResourceLocation> unstartedTasks = getUnstartedTasks(player);
        return (assignedTasks != null && assignedTasks.isEmpty())
                && (unstartedTasks != null && !unstartedTasks.isEmpty());
    }

    public static boolean canRunNext(Player player) {
        if (!isServerPlayer(player)) {
            LOGGER.warn("Non-server players cannot run the '/advhunt next' command");
            return false;
        }
        MinigameData serverConfig = AdvancementHunting.data;
        if (serverConfig == null) {
            LOGGER.warn("Unable to fetch server config for ongoing minigame");
            return false;
        }
        return serverConfig.getMode() == Minigame.MinigameMode.COMMAND;
    }

    public static List<ResourceLocation> getAssignedTasks(Player player) {
        Map<ResourceLocation, TaskProgress> playerProgress = getPlayerProgress(player);
        return playerProgress.entrySet().stream()
                .filter(entry -> entry.getValue() == TaskProgress.ASSIGNED)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    public static List<ResourceLocation> getUnstartedTasks(Player player) {
        Map<ResourceLocation, TaskProgress> playerProgress = getPlayerProgress(player);
        return playerProgress.entrySet().stream()
                .filter(entry -> entry.getValue() == TaskProgress.NOT_STARTED)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    public static List<ResourceLocation> getStartedOrCompleteTasks(Player player) {
        Map<ResourceLocation, TaskProgress> playerProgress = getPlayerProgress(player);
        return playerProgress.entrySet().stream()
                .filter(entry -> entry.getValue() != TaskProgress.NOT_STARTED)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    public static ResourceLocation getRandomAdvancement(Player player) {
        List<ResourceLocation> playerProgress = getUnstartedTasks(player);
        if (playerProgress == null) {
            LOGGER.warn("Either player is non-server player, or something went wrong");
            return null;
        }
        if (playerProgress.isEmpty()) {
            handleEmptyTaskList(player);
            return null;
        }
        return playerProgress.get((int) (Math.random() * playerProgress.size()));
    }

    public static void handleEmptyTaskList(Player player) {
        List<ResourceLocation> assignedTasks = getAssignedTasks(player);
        if (assignedTasks == null) {
            LOGGER.warn("Unable to get assigned tasks of player");
            return;
        }
        if (assignedTasks.isEmpty()) {
            handleGameOver(player);
        } else {
            sendMessageToPlayer(player, "No more advancements to assign! Complete your current assignments to win the game!", ChatFormatting.AQUA);
        }
    }

    public static boolean startMinigame(Player player) {
        if (!isServerPlayer(player)) {
            LOGGER.warn("Non-server players cannot start minigame sessions");
            return false;
        }
        MinigameData serverConfig = AdvancementHunting.data;
        if (serverConfig == null) {
            LOGGER.warn("Unable to fetch server config");
            return false;
        }
        int startCount = serverConfig.getStartingCount();
        int i = 0;
        while (i < startCount) {
            ResourceLocation randomAdv = getRandomAdvancement(player);
            if (randomAdv == null && getPlayerParticipation(player) != ParticipationStatus.WINNER) {
                LOGGER.warn("Something went wrong");
                return false;
            }
            updatePlayerProgress(player, randomAdv, TaskProgress.ASSIGNED);
            if (randomAdvancementCompleted(player, randomAdv)) {
                updateIfActiveTask(player, randomAdv);
                if (serverConfig.getMode() == Minigame.MinigameMode.REPLACE) {
                    i++;
                }
            } else {
                i++;
            }
        }
        return true;
    }

    public static ParticipationStatus getPlayerParticipation(Player player) {
        if (!isServerPlayer(player)) {
            LOGGER.warn("Non-server players do not participate");
            return ParticipationStatus.FAKE;
        }
        List<ResourceLocation> startedOrCompleted = getStartedOrCompleteTasks(player);
        if (startedOrCompleted != null) {
            if (startedOrCompleted.isEmpty()) {
                return ParticipationStatus.UNSTARTED;
            }
            List<ResourceLocation> unstarted = getUnstartedTasks(player);
            List<ResourceLocation> assignedTasks = getAssignedTasks(player);
            if (unstarted != null && assignedTasks != null) {
                if (unstarted.isEmpty() && assignedTasks.isEmpty()) {
                    return ParticipationStatus.WINNER;
                }
                return ParticipationStatus.PARTICIPANT;
            }
        }
        return ParticipationStatus.ERROR;
    }

    public static boolean reset(Player player) {
        if (!isServerPlayer(player)) {
            LOGGER.warn("Unable to reset task list of non-server player");
            return false;
        }
        List<ResourceLocation> assigned = getStartedOrCompleteTasks(player);
        if (assigned == null) {
            LOGGER.warn("Something went wrong while fetching assigned tasks");
            return false;
        }
        for (ResourceLocation adv : assigned) {
            updatePlayerProgress(player, adv, TaskProgress.NOT_STARTED);
        }
        return true;
    }

    public static ResourceLocation getNext(Player player) {
        ParticipationStatus status = getPlayerParticipation(player);
        if (status == ParticipationStatus.PARTICIPANT) {
            MinigameData serverConfig = AdvancementHunting.data;
            if (serverConfig == null) {
                LOGGER.warn("Unable to fetch server config");
                return null;
            }
            boolean failsafe = true;
            ResourceLocation finalId = null;
            while (failsafe && finalId == null) {
                ResourceLocation randomAdv = getRandomAdvancement(player);
                if (randomAdv == null && getPlayerParticipation(player) != ParticipationStatus.WINNER) {
                    LOGGER.warn("Something went wrong");
                    failsafe = false;
                }
                updatePlayerProgress(player, randomAdv, TaskProgress.ASSIGNED);
                if (randomAdvancementCompleted(player, randomAdv)) {
                    updateIfActiveTask(player, randomAdv);
                    if (serverConfig.getMode() == Minigame.MinigameMode.REPLACE) {
                        failsafe = false;
                    }
                } else {
                    finalId = randomAdv;
                }
            }
            return finalId;
        }
        if (status == ParticipationStatus.WINNER) {
            handleGameOver(player);
        }
        return null;
    }

    public static boolean isServerPlayer(Player player) {
        return player instanceof ServerPlayer;
    }

    public static void sendAdvancementTask(Player player, ResourceLocation advancement) {
        String modName = AdvancementHelper.getModName(advancement);
        String advName = AdvancementHelper.getAdvancementName(advancement, player.getServer());
        player.sendSystemMessage(Component.literal(" - ").withStyle(ChatFormatting.WHITE)
                .append(Component.literal("[")
                        .append(modName)
                        .append("] ")
                ).withStyle(ChatFormatting.GREEN)
                .append(advName)
        );
    }

    // Private helper methods
    private static void handleGameOver(Player player) {
        List<ResourceLocation> assignedTasks = getAssignedTasks(player);
        List<ResourceLocation> unassignedTasks = getUnstartedTasks(player);
        if (assignedTasks == null || unassignedTasks == null) {
            LOGGER.warn("Unable to fetch either assigned or unstarted tasks of player");
            return;
        }
        if (assignedTasks.isEmpty() && unassignedTasks.isEmpty()) {
            sendMessageToPlayer(player, "Congratulations! You've completed every single advancement in the game! You win!", ChatFormatting.GOLD);
        }
    }

    private static void sendMessageToPlayer(Player player, String msg, @Nullable ChatFormatting format) {
        MutableComponent msgComponent = Component.literal(msg);
        if (format != null) {
            msgComponent.withStyle(format);
        }
        player.sendSystemMessage(msgComponent);
    }

    private static void onAdvancementCompletion(Player player) {
        MinigameData serverConfig = AdvancementHunting.data;
        if (serverConfig == null) {
            LOGGER.warn("Unable to get server config");
            return;
        }
        if (serverConfig.getMode() == Minigame.MinigameMode.REPLACE) {
            ResourceLocation nextAdv = getNext(player);
            if (nextAdv != null) {
                sendMessageToPlayer(player, "You received a new advancement to complete:", null);
                sendAdvancementTask(player, nextAdv);
            }
        }
    }

    private static boolean randomAdvancementCompleted(Player player, ResourceLocation advancementId) {
        if (player instanceof ServerPlayer serverPlayer) {
            AdvancementHolder holder = serverPlayer.server.getAdvancements().get(advancementId);
            return holder != null && serverPlayer.getAdvancements().getOrStartProgress(holder).isDone();
        }
        return false;
    }
}
