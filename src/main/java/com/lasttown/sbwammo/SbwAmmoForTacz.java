package com.lasttown.sbwammo;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

@Mod(SbwAmmoForTacz.MOD_ID)
public class SbwAmmoForTacz {
    public static final String MOD_ID = "sbwammo";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SbwAmmoForTacz() {
        TaczGuns.load();
        SbwReserve.load();
        MinecraftForge.EVENT_BUS.addListener(SbwAmmoForTacz::onRegisterCommands);
        LOGGER.info("SBW Ammo for TACZ loaded: TACZ guns draw from Superb Warfare ammo reserves");
    }

    private static void onRegisterCommands(RegisterCommandsEvent event) {
        SbwAmmoCommand.register(event);
    }
}
