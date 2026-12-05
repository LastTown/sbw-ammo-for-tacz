package com.lasttown.sbwammo;

import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

@Mod(SbwAmmoForTacz.MOD_ID)
public class SbwAmmoForTacz {
    public static final String MOD_ID = "sbwammo";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SbwAmmoForTacz() {
        LOGGER.info("SBW Ammo for TACZ loaded (skeleton, no hook yet)");
        // TODO 1: read SBW player ammo reserve (inspect superbwarfare jar for the capability/data class).
        // TODO 2: hook TACZ ammo lookup/consume (check TACZ API: gun reload ammo-count source) via event or mixin.
        // TODO 3: use AmmoMapping.sbwTypeFor(tacz ammo id) to pick the SBW reserve to consume.
    }
}
