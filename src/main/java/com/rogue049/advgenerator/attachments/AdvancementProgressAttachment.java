package com.rogue049.advgenerator.attachments;

import com.mojang.serialization.Codec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

public class AdvancementProgressAttachment {
    private static final HashMap<ResourceLocation, TaskProgress> tasks = new HashMap<>();
    public static final String TASK_PROGRESS_KEY = "task_progress";
    public static final String SCORE_KEY = "score";

    public enum TaskProgress implements StringRepresentable {
        NOT_STARTED("not_started"),
        ASSIGNED("assigned"),
        COMPLETED("completed");
        public static final Codec<TaskProgress> CODEC =
                StringRepresentable.fromEnum(TaskProgress::values);
        private final String name;
        TaskProgress(String name) {
            this.name = name;
        }
        @Override
        public @NotNull String getSerializedName() {
            return name;
        }
    }

    public static final Codec<Map<ResourceLocation, TaskProgress>> CODEC =
            Codec.unboundedMap(ResourceLocation.CODEC, TaskProgress.CODEC);
}
