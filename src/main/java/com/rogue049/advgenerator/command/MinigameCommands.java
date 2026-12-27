package com.rogue049.advgenerator.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.rogue049.advgenerator.AdvancementHunting;
import com.rogue049.advgenerator.config.MinigameConfig;
import com.rogue049.advgenerator.server.Minigame;
import com.rogue049.advgenerator.server.MinigameData;
import com.rogue049.advgenerator.server.MinigameHelper;
import com.rogue049.advgenerator.util.AdvancementHelper;
import com.rogue049.advgenerator.util.NeoForgePlatformHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Predicate;

public class MinigameCommands {
    private static final Logger LOGGER = AdvancementHunting.LOGGER;
    public static class DefaultableIntArgumentType implements ArgumentType<Integer> {
        @Override
        public Integer parse(StringReader reader) throws CommandSyntaxException {
            String input = reader.readUnquotedString();
            if (input.equals("~")) {
                return null;
            }
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                throw CommandSyntaxException.BUILT_IN_EXCEPTIONS
                        .readerInvalidInt()
                        .createWithContext(reader, input);
            }
        }
        public static DefaultableIntArgumentType defaultableInt() {
            return new DefaultableIntArgumentType();
        }
        public static Integer getValue(CommandContext<?> context, String name) {
            return context.getArgument(name, Integer.class);
        }
    }
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        Predicate<CommandSourceStack> isOp = (source) -> source.getServer().isSingleplayer() || source.hasPermission(2);
        var cmd = Commands.literal("advhunt")
                .then(Commands.literal("help")
                        .executes(context -> help(context.getSource()))
                )
                .then(Commands.literal("start")
                        .executes(context -> start(context.getSource()))
                )
                .then(Commands.literal("reset")
                        .executes(context -> reset(context.getSource()))
                )
                .then(Commands.literal("next")
                        .executes(context -> next(context.getSource()))
                )
                .then(Commands.literal("announce")
                        .executes(context -> announce(context.getSource()))
                )
                .then(Commands.literal("get")
                        .then(Commands.literal("score")
                                .executes(context -> score(context.getSource()))
                        )
                        .then(Commands.literal("mode")
                                .executes(context -> mode(context.getSource()))
                        )
                        .then(Commands.literal("points")
                                .executes(context -> points(context.getSource()))
                        )
                        .then(Commands.literal("info")
                                .executes(context -> info(context.getSource()))
                        )
                        .then(Commands.literal("tasks")
                                .executes(context -> tasks(context.getSource())))
                )
                .then(Commands.literal("set")
                        .then(Commands.literal("mode")
                                .requires(isOp)
                                .then(Commands.argument("mode", StringArgumentType.string())
                                        .executes(ctx -> setMode(ctx.getSource(), ctx.getArgument("mode", String.class)))
                                )
                        )
                        .then(Commands.literal("points")
                                .requires(isOp)
                                .then(Commands.argument("root", DefaultableIntArgumentType.defaultableInt())
                                        .then(Commands.argument("regular", DefaultableIntArgumentType.defaultableInt())
                                                .then(Commands.argument("goal", DefaultableIntArgumentType.defaultableInt())
                                                        .then(Commands.argument("challenge", DefaultableIntArgumentType.defaultableInt())
                                                                .executes(MinigameCommands::setPoints)
                                                        )
                                                )
                                        )
                                ))
                )
                .then(Commands.literal("default")
                        .then(Commands.literal("mode")
                                .requires(isOp)
                                .executes(context -> defaultMode(context.getSource()))
                        )
                        .then(Commands.literal("points")
                                .requires(isOp)
                                .executes(context -> defaultPoints(context.getSource()))
                        )
                        .then(Commands.literal("all")
                                .requires(isOp)
                                .executes(context -> defaultAll(context.getSource()))
                        )
                );
        var cmd1 = dispatcher.register(cmd);
    }

    // Private Helper Methods \\
    private static int help(CommandSourceStack source) {
        sendMsg(source, "Advancement Hunting Commands:", null);
        sendMsg(source, "Start: Join the ongoing game and receive a list of starting tasks", null);
        sendMsg(source, "Reset: Reset your minigame progress to be able to start over", null);
        sendMsg(source, "Next: If the game allows it, receive another advancement task", null);
        sendMsg(source, "Announce: Broadcast your minigame score to the entire server", null);
        sendMsg(source, "Get: Prints your score (score), the current game mode (mode), point rewards (points), " +
                "your advancement tasks (tasks), or all info (info)", null);
        sendMsg(source, "Set (requires OP): changes the current game mode (mode) or point rewards (points)", null);
        sendMsg(source, "Default (requires OP): resets current game mode (mode), point rewards (points), or all (all) " +
                "back to their default values", null);
        return 1;
    }

    private static int start(CommandSourceStack source) {
        if (!MinigameHelper.canStartGame(source.getPlayer())) {
            sendMsg(source, "You are not currently able to start a game - restart first", ChatFormatting.RED);
        } else {
            boolean gameStarted = MinigameHelper.startMinigame(source.getPlayer());
            if (gameStarted) {
                tasks(source);
            } else {
                sendMsg(source, "Something went wrong while generating random starting advancements", ChatFormatting.RED);
                return 0;
            }
        }
        return 1;
    }

    private static int reset(CommandSourceStack source) {
        if (MinigameHelper.reset(source.getPlayer())) {
            sendMsg(source, "Successfully reset your minigame progress", ChatFormatting.GREEN);
            return 1;
        }
        sendMsg(source, "Unable to reset your minigame progress", ChatFormatting.RED);
        return 0;
    }

    private static int next(CommandSourceStack source) {
        if (MinigameHelper.canRunNext(source.getPlayer())) {
            ResourceLocation nextAdv = MinigameHelper.getNext(source.getPlayer());
            sendMsg(source, "Next advancement:", null);
            sendAdvancementTask(source, nextAdv);
        }
        return 1;
    }

    private static int announce(CommandSourceStack source) {
        Integer score = MinigameHelper.getPlayerScore(source.getPlayer());
        if (score == null) {
            LOGGER.warn("Unable to fetch score");
            sendMsg(source, "Unable to fetch your score", ChatFormatting.DARK_RED);
        } else {
            source.getServer().getPlayerList().broadcastSystemMessage(
                    Component.literal("Player ")
                            .append(source.getDisplayName()).withStyle(ChatFormatting.GOLD)
                            .append(" currently has a score of ")
                            .append(String.valueOf(score)).withStyle(ChatFormatting.GREEN)
                            .append("!"), false
            );
        }
        return 1;
    }

    private static int score(CommandSourceStack source) {
        Integer score = MinigameHelper.getPlayerScore(source.getPlayer());
        if (score == null) {
            LOGGER.warn("Unable to fetch score");
            sendMsg(source, "Unable to fetch your score", ChatFormatting.DARK_RED);
        }
        source.sendSystemMessage(Component.literal("You currently have ")
                .append(String.valueOf(score)).withStyle(ChatFormatting.GREEN)
                .append(" points")
        );
        return 1;
    }

    private static int mode(CommandSourceStack source) {
        MinigameData serverConfig = AdvancementHunting.data;
        if (serverConfig == null) {
            LOGGER.warn("Unable to fetch saved data");
            return 0;
        }
        source.sendSystemMessage(Component.literal("The current game mode is ")
                .append(serverConfig.getMode().toString()));
        return 1;
    }

    private static int points(CommandSourceStack source) {
        MinigameData serverConfig = AdvancementHunting.data;
        if (serverConfig == null) {
            LOGGER.warn("Unable to fetch saved data");
            return 0;
        }
        sendMsg(source, "Current point distribution:", null);
        source.sendSystemMessage(Component.literal(" - Root: ")
                .append(String.valueOf(serverConfig.getRootRewards())));
        source.sendSystemMessage(Component.literal(" - Regular: ")
                .append(String.valueOf(serverConfig.getRegularRewards())));
        source.sendSystemMessage(Component.literal(" - Goals: ")
                .append(String.valueOf(serverConfig.getGoalRewards())));
        source.sendSystemMessage(Component.literal(" - Challenges: ")
                .append(String.valueOf(serverConfig.getChallengeRewards())));
        return 1;
    }

    private static int info(CommandSourceStack source) {
        Integer scoreInt = MinigameHelper.getPlayerScore(source.getPlayer());
        String scoreString = (scoreInt == null) ? "N/A" : String.valueOf(scoreInt);
        MinigameHelper.ParticipationStatus status = MinigameHelper.getPlayerParticipation(source.getPlayer());
        String statusString = switch (status) {
            case FAKE -> "Non-server player";
            case ERROR -> "Something went wrong";
            case WINNER -> "Game won!";
            case PARTICIPANT -> "Active participant";
            case UNSTARTED -> "Not yet playing";
        };
        sendMsg(source, "All current game info:", ChatFormatting.GREEN);
        source.sendSystemMessage(Component.literal("Your current participation status: ")
                .append(statusString));
        source.sendSystemMessage(Component.literal("Score: ")
                .append(scoreString));
        mode(source);
        points(source);
        tasks(source);
        return 1;
    }

    private static int tasks(CommandSourceStack source) {
        List<ResourceLocation> tasks = MinigameHelper.getAssignedTasks(source.getPlayer());
        if (tasks == null) {
            sendMsg(source, "Unable to fetch your current task list", ChatFormatting.DARK_RED);
        } else if (tasks.isEmpty()) {
            List<ResourceLocation> inactiveTasks = MinigameHelper.getUnstartedTasks(source.getPlayer());
            if (inactiveTasks == null) {
                sendMsg(source, "Unable to verify game participation status", ChatFormatting.DARK_RED);
            } else if(inactiveTasks.isEmpty()) {
                sendMsg(source, "You've completed all advancements and have beaten the minigame!", ChatFormatting.GREEN);
            } else {
                sendMsg(source, "No active tasks at this moment!", null);
            }
        } else {
            NeoForgePlatformHelper helper = AdvancementHunting.platformHelper;
            if (helper == null) {
                LOGGER.warn("Unable to fetch platform helper");
                sendMsg(source, "Unable to fetch platform helper", ChatFormatting.DARK_RED);
                return 0;
            }
            sendMsg(source, "Your current task list:", null);
            for(ResourceLocation id : tasks) {
                sendAdvancementTask(source, id);
            }
        }
        return 1;
    }

    private static void sendAdvancementTask(CommandSourceStack source, ResourceLocation advancement) {
        if (source.getPlayer() == null) {
            LOGGER.warn("Received null-value player");
            return;
        }
        MinigameHelper.sendAdvancementTask(source.getPlayer(), advancement);
    }

    private static int setMode(CommandSourceStack source, String mode) {
        try {
            Minigame.MinigameMode gameMode = Minigame.MinigameMode.valueOf(mode.toUpperCase());
            MinigameData data = AdvancementHunting.data;
            if (data == null) {
                LOGGER.warn("Unable to fetch server config");
                sendMsg(source, "Unable to apply changes", ChatFormatting.RED);
                return 0;
            } else {
                data.setMode(gameMode);
                sendMsg(source, "Successfully updated game mode", ChatFormatting.GREEN);
                return 1;
            }
        } catch (IllegalArgumentException e) {
            sendMsg(source, "Invalid argument. Valid game modes are 'command', 'daily', and 'replace'", ChatFormatting.RED);
            return 0;
        }
    }

    private static int setPoints(CommandContext<CommandSourceStack> context) {
        Integer root = DefaultableIntArgumentType.getValue(context, "root");
        Integer regular = DefaultableIntArgumentType.getValue(context, "regular");
        Integer goal = DefaultableIntArgumentType.getValue(context, "goal");
        Integer challenge = DefaultableIntArgumentType.getValue(context, "challenge");
        MinigameData data = AdvancementHunting.data;
        if (data == null) {
            LOGGER.warn("Unable to fetch server config");
            sendMsg(context.getSource(), "Unable to update point reward values", ChatFormatting.RED);
            return 0;
        }
        data.setAllRewards(root, regular, goal, challenge);
        sendMsg(context.getSource(), "Successfully changed point rewards", ChatFormatting.GREEN);
        return 1;
    }

    private static int defaultMode(CommandSourceStack source) {
        MinigameData data = AdvancementHunting.data;
        if (data == null) {
            LOGGER.warn("Unable to fetch server config");
            sendMsg(source, "Unable to reset game mode to default", ChatFormatting.RED);
            return 0;
        }
        data.setMode(MinigameConfig.DEFAULT_MODE.get());
        sendMsg(source, "Successfully reset game mode back to default", ChatFormatting.GREEN);
        return 1;
    }

    private static int defaultPoints(CommandSourceStack source) {
        MinigameData data = AdvancementHunting.data;
        if (data == null) {
            LOGGER.warn("Unable to fetch server config");
            sendMsg(source, "Unable to reset game mode to default", ChatFormatting.RED);
            return 0;
        }
        data.setAllRewards(
                MinigameConfig.DEFAULT_ROOT_POINTS.get(),
                MinigameConfig.DEFAULT_REGULAR_POINTS.get(),
                MinigameConfig.DEFAULT_GOAL_POINTS.get(),
                MinigameConfig.DEFAULT_CHALLENGE_POINTS.get()
        );
        sendMsg(source, "Successfully reset point rewards back to default values", ChatFormatting.GREEN);
        return 1;
    }

    private static int defaultAll(CommandSourceStack source) {
        int statusMode = defaultMode(source);
        int statusPoints = defaultPoints(source);
        return (statusMode == 1 && statusPoints == 1) ? 1 : 0;
    }

    private static void sendMsg(CommandSourceStack source, String msg, @Nullable ChatFormatting color) {
        var c = Component.literal(msg);
        if (color != null) {
            c.withStyle(color);
        }
        source.sendSystemMessage(c);
    }
}
