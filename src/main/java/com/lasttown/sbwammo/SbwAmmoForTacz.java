package com.lasttown.sbwammo;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(SbwAmmoForTacz.MOD_ID)
public class SbwAmmoForTacz {
    public static final String MOD_ID = "sbwammo";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SbwAmmoForTacz() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, SbwAmmoConfig.SPEC);
        TaczGuns.load();
        SbwReserve.load();
        SbwAmmoItems.load();
        MinecraftForge.EVENT_BUS.addListener(SbwAmmoForTacz::onRegisterCommands);
        MinecraftForge.EVENT_BUS.addListener(SbwAmmoForTacz::onItemTooltip);
        LOGGER.info("SBW Ammo for TACZ loaded: TACZ guns draw from Superb Warfare ammo");
    }

    private static void onRegisterCommands(RegisterCommandsEvent event) {
        SbwAmmoCommand.register(event);
    }

    private static void onItemTooltip(ItemTooltipEvent event) {
        SbwAmmoTooltip.onItemTooltip(event);
    }
}
