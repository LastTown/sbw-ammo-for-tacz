package com.lasttown.sbwammo;

import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Maps a TACZ calibre (the ammo id a gun declares) to one of Superb Warfare's five ammo types.
 * <p>
 * SBW has no per-calibre ids: a player's reserve is split into exactly five buckets, so every TACZ
 * calibre has to be assigned to one of them. Calibres that match nothing keep TACZ's own behaviour.
 */
public final class AmmoMapping {
    public enum SbwType {
        HANDGUN, RIFLE, SHOTGUN, SNIPER, HEAVY;

        @Nullable
        static SbwType byName(String name) {
            for (SbwType type : values()) {
                if (type.name().equalsIgnoreCase(name)) {
                    return type;
                }
            }
            return null;
        }

        /**
         * @return the name SBW stores this type under, in a save or in an ammo box: {@code RifleAmmo}
         */
        public String serializationName() {
            String name = name().toLowerCase(Locale.ROOT);
            return Character.toUpperCase(name.charAt(0)) + name.substring(1) + "Ammo";
        }
    }

    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9]");

    /**
     * Calibre name (lowercase, punctuation stripped) -> SBW type. Checked before the keyword rules.
     */
    private static final Map<String, SbwType> EXACT = Map.ofEntries(
            Map.entry("9mm", SbwType.HANDGUN),
            Map.entry("9x19", SbwType.HANDGUN),
            Map.entry("9x18", SbwType.HANDGUN),
            Map.entry("45acp", SbwType.HANDGUN),
            Map.entry("57x28", SbwType.HANDGUN),
            Map.entry("46x30", SbwType.HANDGUN),
            Map.entry("22lr", SbwType.HANDGUN),
            Map.entry("22wmr", SbwType.HANDGUN),
            Map.entry("357mag", SbwType.HANDGUN),
            Map.entry("50ae", SbwType.HANDGUN),
            Map.entry("556x45", SbwType.RIFLE),
            Map.entry("545x39", SbwType.RIFLE),
            Map.entry("762x39", SbwType.RIFLE),
            Map.entry("762x51", SbwType.RIFLE),
            Map.entry("58x42", SbwType.RIFLE),
            Map.entry("12g", SbwType.SHOTGUN),
            Map.entry("338", SbwType.SNIPER),
            Map.entry("3006", SbwType.SNIPER),
            Map.entry("762x54r", SbwType.SNIPER),
            Map.entry("50bmg", SbwType.SNIPER)
    );

    private static final String[] SHOTGUN_KEYS = {"12g", "20g", "410", "gauge", "shotgun", "shell", "buckshot"};
    private static final String[] SNIPER_KEYS = {"bmg", "338", "3006", "308", "x54", "mosin", "sniper", "127", "50cal", "lapua"};
    private static final String[] HANDGUN_KEYS = {"9mm", "9x19", "9x18", "45acp", "380", "357", "44mag", "22lr", "22wmr", "46x30", "57x28", "32acp", "25acp", "50ae", "handgun", "pistol"};
    private static final String[] RIFLE_KEYS = {"556", "545", "762", "58x42", "68x", "rifle", "300blk"};

    private AmmoMapping() {}

    /**
     * @param taczGunType the {@code type} of a TACZ gun index: pistol, rifle, smg, shotgun, sniper, mg...
     * @return the SBW reserve that category uses, or null when it has no firearms equivalent
     */
    @Nullable
    public static SbwType sbwTypeForGunType(@Nullable String taczGunType) {
        if (taczGunType == null) {
            return null;
        }
        return switch (taczGunType.toLowerCase(Locale.ROOT)) {
            case "pistol", "smg" -> SbwType.HANDGUN;
            case "rifle", "mg", "minigun" -> SbwType.RIFLE;
            case "shotgun" -> SbwType.SHOTGUN;
            case "sniper" -> SbwType.SNIPER;
            case "heavy" -> SbwType.HEAVY;
            default -> null;
        };
    }

    /**
     * @param taczAmmoId the ammo id a TACZ gun declares (e.g. {@code tacz:556x45})
     * @return the SBW reserve that gun draws from, or null to leave the gun on TACZ ammo
     */
    @Nullable
    public static SbwType sbwTypeFor(ResourceLocation taczAmmoId) {
        // Gun packs namespace their calibres, so only the path says anything.
        String calibre = normalize(taczAmmoId.getPath());

        SbwType exact = EXACT.get(calibre);
        if (exact != null) {
            return exact;
        }
        // Order matters: 12g is not a handgun round and 762x54r is not a rifle round.
        if (containsAny(calibre, SHOTGUN_KEYS)) {
            return SbwType.SHOTGUN;
        }
        if (containsAny(calibre, SNIPER_KEYS)) {
            return SbwType.SNIPER;
        }
        if (containsAny(calibre, HANDGUN_KEYS)) {
            return SbwType.HANDGUN;
        }
        if (containsAny(calibre, RIFLE_KEYS)) {
            return SbwType.RIFLE;
        }
        return null;
    }

    private static String normalize(String calibre) {
        return NON_ALPHANUMERIC.matcher(calibre.toLowerCase(Locale.ROOT)).replaceAll("");
    }

    private static boolean containsAny(String calibre, String[] keys) {
        for (String key : keys) {
            if (calibre.contains(key)) {
                return true;
            }
        }
        return false;
    }
}
