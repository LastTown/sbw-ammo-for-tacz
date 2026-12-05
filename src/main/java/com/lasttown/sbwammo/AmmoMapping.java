package com.lasttown.sbwammo;

import java.util.Map;

public final class AmmoMapping {
    public enum SbwType { HANDGUN, RIFLE, SHOTGUN, SNIPER, HEAVY }

    // TACZ ammo path -> SBW ammo type. Verify ids in-game before relying on them.
    public static final Map<String, SbwType> TACZ_TO_SBW = Map.ofEntries(
        Map.entry("9mm", SbwType.HANDGUN),
        Map.entry("45acp", SbwType.HANDGUN),
        Map.entry("57x28", SbwType.HANDGUN),
        Map.entry("22lr", SbwType.HANDGUN),
        Map.entry("357mag", SbwType.HANDGUN),
        Map.entry("50ae", SbwType.HANDGUN),
        Map.entry("556x45", SbwType.RIFLE),
        Map.entry("762x39", SbwType.RIFLE),
        Map.entry("762x51", SbwType.RIFLE),
        Map.entry("12g", SbwType.SHOTGUN),
        Map.entry("338", SbwType.SNIPER),
        Map.entry("30_06", SbwType.SNIPER),
        Map.entry("50bmg", SbwType.SNIPER)
    );

    private AmmoMapping() {}

    public static SbwType sbwTypeFor(String taczAmmoPath) {
        return TACZ_TO_SBW.get(taczAmmoPath);
    }
}
