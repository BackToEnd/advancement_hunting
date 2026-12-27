package com.rogue049.advgenerator;

import com.mojang.serialization.Codec;
import com.rogue049.advgenerator.attachments.AdvancementProgressAttachment;
import com.rogue049.advgenerator.command.MinigameCommands;
import com.rogue049.advgenerator.config.MinigameConfig;
import com.rogue049.advgenerator.server.Minigame;
import com.rogue049.advgenerator.server.MinigameData;
import com.rogue049.advgenerator.util.NeoForgePlatformHelper;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.commands.synchronization.ArgumentTypeInfos;
import net.minecraft.commands.synchronization.SingletonArgumentInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(AdvancementHunting.MODID)
public class AdvancementHunting {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "advancementhunting";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();

    public static NeoForgePlatformHelper platformHelper = null;

    public static final DeferredRegister<ArgumentTypeInfo<?, ?>> COMMAND_ARGUMENT_TYPES =
            DeferredRegister.create(Registries.COMMAND_ARGUMENT_TYPE, MODID);
    public static final DeferredHolder<ArgumentTypeInfo<?, ?>, SingletonArgumentInfo<MinigameCommands.DefaultableIntArgumentType>> DEFAULTABLE_INT =
            COMMAND_ARGUMENT_TYPES.register(
                    "defaultable_int", () -> ArgumentTypeInfos.registerByClass(
                            MinigameCommands.DefaultableIntArgumentType.class,
                            SingletonArgumentInfo.contextFree(MinigameCommands.DefaultableIntArgumentType::new))
            );

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(
            NeoForgeRegistries.ATTACHMENT_TYPES, MODID
    );
    public static final Supplier<AttachmentType<Map<ResourceLocation, AdvancementProgressAttachment.TaskProgress>>> TASK_PROGRESS =
            ATTACHMENT_TYPES.register(
                    AdvancementProgressAttachment.TASK_PROGRESS_KEY, () ->
                            AttachmentType.<Map<ResourceLocation, AdvancementProgressAttachment.TaskProgress>>builder(
                                    (Supplier<Map<ResourceLocation, AdvancementProgressAttachment.TaskProgress>>) HashMap<ResourceLocation, AdvancementProgressAttachment.TaskProgress>::new
                            ).serialize(AdvancementProgressAttachment.CODEC).copyOnDeath().build()
            );
    public static final Supplier<AttachmentType<Integer>> SCORE = ATTACHMENT_TYPES.register(
            AdvancementProgressAttachment.SCORE_KEY, () ->
                    AttachmentType.<Integer>builder(() -> 0).serialize(Codec.INT).copyOnDeath().build()
    );

    public static Minigame minigame;

    public static MinigameData data;

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public AdvancementHunting(IEventBus modEventBus, ModContainer modContainer) {
        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);
        AdvancementHunting.setMinigameData(null);
        AdvancementHunting.minigame = new Minigame();

        COMMAND_ARGUMENT_TYPES.register(modEventBus);
        ATTACHMENT_TYPES.register(modEventBus);

        // Register ourselves for server and other game events we are interested in.
        // Note that this is necessary if and only if we want *this* class (AdvancementHunting) to respond directly to events.
        // Do not add this line if there are no @SubscribeEvent-annotated functions in this class, like onServerStarting() below.
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(minigame);

        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
        modContainer.registerConfig(ModConfig.Type.COMMON, MinigameConfig.CONFIG_SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        // Some common setup code
        LOGGER.info("HELLO FROM COMMON SETUP");
    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        // Do something when the server starts
        LOGGER.info("HELLO from server starting");
        ServerLevel level = event.getServer().getLevel(Level.OVERWORLD);
        if (level != null) {
            MinigameData data = level.getDataStorage().computeIfAbsent(
                    new SavedData.Factory<>(MinigameData::create, MinigameData::load), MinigameData.DATA_KEY
            );
            setMinigameData(data);
        }
        if (AdvancementHunting.platformHelper == null) {
            AdvancementHunting.platformHelper = new NeoForgePlatformHelper();
        }
    }

    @SubscribeEvent
    public void registerCommands(RegisterCommandsEvent event) {
        MinigameCommands.register(event.getDispatcher());
    }

    private static void setMinigameData(MinigameData data) {
        AdvancementHunting.data = data;
    }
}
