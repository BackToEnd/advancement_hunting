package com.rogue049.advgenerator.util;

import com.google.common.base.Suppliers;
import com.rogue049.advgenerator.AdvancementHunting;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.IModInfo;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;

public class NeoForgePlatformHelper {
    private static final Logger LOGGER = AdvancementHunting.LOGGER;
    private final Map<String, IModInfo> modList;

    public NeoForgePlatformHelper() {
        this.modList = new HashMap<>();
        ModList.get()
                .getMods()
                .forEach(mod -> this.modList.put(mod.getModId(), mod));
        LOGGER.debug("Obtained modlist of length {}", this.modList.size());
    }

    public String getModName(String modId) {
        IModInfo modInfo = this.modList.get(modId);
        if (modInfo == null) {
            LOGGER.warn("Unable to get IModInfo to mod ID {}", modId);
            return modId;
        }
        return modInfo.getDisplayName();
    }
}
