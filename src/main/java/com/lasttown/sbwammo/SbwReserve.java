package com.lasttown.sbwammo;

import com.lasttown.sbwammo.AmmoMapping.SbwType;
import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.EnumMap;
import java.util.Map;

/**
 * Reads and spends Superb Warfare's per-player ammo reserve (the {@code superbwarfare:player_variables}
 * capability, exposed as {@code com.atsuishio.superbwarfare.data.gun.Ammo#get/set(Player, int)}).
 * <p>
 * Reached through reflection for the same reason as TACZ (no maven artifact to compile against).
 */
public final class SbwReserve {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final Map<SbwType, Object> CONSTANTS = new EnumMap<>(SbwType.class);

    private static boolean available;
    private static boolean failureLogged;
    private static Method getPlayerAmmo;
    private static Method setPlayerAmmo;
    private static Method addPlayerAmmo;

    private SbwReserve() {}

    public static boolean isAvailable() {
        return available;
    }

    public static void load() {
        try {
            Class<?> ammoClass = Class.forName("com.atsuishio.superbwarfare.data.gun.Ammo");
            for (Object constant : ammoClass.getEnumConstants()) {
                if (constant instanceof Enum<?> value) {
                    SbwType type = SbwType.byName(value.name());
                    if (type != null) {
                        CONSTANTS.put(type, constant);
                    }
                }
            }
            getPlayerAmmo = ammoClass.getMethod("get", Player.class);
            setPlayerAmmo = ammoClass.getMethod("set", Player.class, int.class);
            // Resolved on its own: losing add() must not stop get() and set() from working.
            addPlayerAmmo = findAddMethod(ammoClass);
            available = !CONSTANTS.isEmpty() && getPlayerAmmo != null && setPlayerAmmo != null;
            LOGGER.info("SBW Ammo for TACZ: Superb Warfare reserve ready={} (ammo types {}, get {}, set {}, "
                            + "add {})",
                    available, CONSTANTS.size(), ready(getPlayerAmmo), ready(setPlayerAmmo),
                    ready(addPlayerAmmo));
            if (!available) {
                LOGGER.error("SBW Ammo for TACZ could not read Superb Warfare's ammo reserve "
                        + "(0.8.x is required)");
            }
        } catch (ReflectiveOperationException e) {
            available = false;
            LOGGER.error("SBW Ammo for TACZ could not read Superb Warfare's ammo reserve "
                    + "(0.8.x is required)", e);
        }
    }

    @Nullable
    private static Method findAddMethod(Class<?> ammoClass) {
        try {
            return ammoClass.getMethod("add", Player.class, int.class);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    private static String ready(@Nullable Object member) {
        return member == null ? "missing" : "ok";
    }

    /**
     * @return how many rounds of that type the player has in reserve, 0 when unknown
     */
    public static int peek(Player player, SbwType type) {
        Object constant = CONSTANTS.get(type);
        if (!available || constant == null) {
            return 0;
        }
        try {
            Object count = getPlayerAmmo.invoke(constant, player);
            return count instanceof Integer value ? Math.max(value, 0) : 0;
        } catch (ReflectiveOperationException e) {
            logFailure(e);
            return 0;
        }
    }

    /**
     * Spends up to {@code amount} rounds from the reserve.
     *
     * @return how many rounds were actually spent
     */
    public static int take(Player player, SbwType type, int amount) {
        if (amount <= 0 || player.level().isClientSide()) {
            return 0;
        }
        Object constant = CONSTANTS.get(type);
        if (!available || constant == null) {
            return 0;
        }
        int current = peek(player, type);
        int taken = Math.min(current, amount);
        if (taken <= 0) {
            return 0;
        }
        try {
            Object accepted = setPlayerAmmo.invoke(constant, player, current - taken);
            // set() refuses a count above the configured limit and returns false
            if (accepted instanceof Boolean ok && !ok) {
                return 0;
            }
            return taken;
        } catch (ReflectiveOperationException e) {
            logFailure(e);
            return 0;
        }
    }

    /**
     * Puts rounds back into the reserve, as right-clicking an SBW ammo item does.
     *
     * @return false when the reserve is already at its configured limit, so nothing was added
     */
    public static boolean give(Player player, SbwType type, int amount) {
        Object constant = CONSTANTS.get(type);
        if (!available || constant == null || addPlayerAmmo == null || amount <= 0
                || player.level().isClientSide()) {
            return false;
        }
        try {
            Object accepted = addPlayerAmmo.invoke(constant, player, amount);
            return !(accepted instanceof Boolean ok) || ok;
        } catch (ReflectiveOperationException e) {
            logFailure(e);
            return false;
        }
    }

    /**
     * @return the SBW type of one of its {@code Ammo} enum constants, or null for anything else
     */
    @Nullable
    public static SbwType typeOf(@Nullable Object ammoConstant) {
        if (!(ammoConstant instanceof Enum<?> value)) {
            return null;
        }
        for (Map.Entry<SbwType, Object> entry : CONSTANTS.entrySet()) {
            if (entry.getValue() == ammoConstant) {
                return entry.getKey();
            }
        }
        return SbwType.byName(value.name());
    }

    private static void logFailure(ReflectiveOperationException e) {
        if (!failureLogged) {
            failureLogged = true;
            LOGGER.error("SBW Ammo for TACZ failed to use Superb Warfare's ammo reserve", e);
        }
    }
}
