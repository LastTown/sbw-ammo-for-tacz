package com.lasttown.sbwammo;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Common config, written to {@code config/sbwammo-common.toml}.
 */
public final class SbwAmmoConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue SBW_FIRST = BUILDER
            .comment("Spend Superb Warfare ammo before TACZ ammo items.",
                    "true  - a reload or a shot uses SBW ammo whenever the player has some, whatever TACZ ammo they carry.",
                    "false - TACZ ammo items are spent first, and SBW ammo only covers what the inventory cannot provide.")
            .define("sbwAmmoFirst", true);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private SbwAmmoConfig() {}

    public static boolean sbwFirst() {
        try {
            return SBW_FIRST.get();
        } catch (IllegalStateException e) {
            // Config not loaded yet (very early call): keep the default.
            return true;
        }
    }
}
