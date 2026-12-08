package com.lasttown.sbwammo;

import com.mojang.logging.LogUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Reads gun data out of TACZ.
 * <p>
 * TACZ is not published to a maven, so this mod compiles against nothing but Forge and reaches the
 * few TACZ methods it needs through reflection. Every member is resolved on its own, at startup, and a
 * failure is logged instead of crashing, so a modpack with a mismatched TACZ only loses the feature.
 */
public final class TaczGuns {
    private static final Logger LOGGER = LogUtils.getLogger();

    // Keys from com.tacz.guns.api.item.nbt.GunItemDataAccessor.
    private static final String GUN_ID_TAG = "GunId";
    private static final String GUN_CURRENT_AMMO_COUNT_TAG = "GunCurrentAmmoCount";

    private static boolean failureLogged;

    private static Method getCommonGunIndex;
    private static Method getGunData;
    private static Method getGunType;
    private static Method getAmmoId;
    private static Method getAmmoCountWithAttachment;

    private TaczGuns() {}

    public static void load() {
        Class<?> indexClass = findClass("com.tacz.guns.resource.index.CommonGunIndex");
        Class<?> dataClass = findClass("com.tacz.guns.resource.pojo.data.gun.GunData");

        getCommonGunIndex = findMethod(findClass("com.tacz.guns.api.TimelessAPI"),
                "getCommonGunIndex", ResourceLocation.class);
        getGunData = findMethod(indexClass, "getGunData");
        getGunType = findMethod(indexClass, "getType");
        getAmmoId = findMethod(dataClass, "getAmmoId");
        getAmmoCountWithAttachment = findMethod(findClass("com.tacz.guns.util.AttachmentDataUtils"),
                "getAmmoCountWithAttachment", ItemStack.class, dataClass);

        LOGGER.info("SBW Ammo for TACZ: TACZ gun index {}, gun data {}, gun type {}, ammo id {}, "
                        + "magazine size {}",
                ready(getCommonGunIndex), ready(getGunData), ready(getGunType), ready(getAmmoId),
                ready(getAmmoCountWithAttachment));
    }

    public static boolean isAvailable() {
        return getCommonGunIndex != null && getGunData != null;
    }

    /**
     * @return the gun's index entry, or null when the stack is not a TACZ gun (or TACZ does not know it)
     */
    @Nullable
    public static Object gunIndexOf(ItemStack gun) {
        if (getCommonGunIndex == null) {
            return null;
        }
        ResourceLocation gunId = gunIdOf(gun);
        if (gunId == null) {
            return null;
        }
        try {
            Object index = getCommonGunIndex.invoke(null, gunId);
            if (!(index instanceof Optional<?> optional) || optional.isEmpty()) {
                return null;
            }
            return optional.get();
        } catch (ReflectiveOperationException e) {
            logFailure(e);
            return null;
        }
    }

    /**
     * @return the gun's data (magazine size, calibre, type, ...), or null when TACZ does not know the gun
     */
    @Nullable
    public static Object gunDataOf(ItemStack gun) {
        Object index = gunIndexOf(gun);
        if (index == null || getGunData == null) {
            return null;
        }
        try {
            return getGunData.invoke(index);
        } catch (ReflectiveOperationException e) {
            logFailure(e);
            return null;
        }
    }

    /**
     * @return the gun's category from its index ("pistol", "rifle", "smg", "shotgun", "sniper", ...)
     */
    @Nullable
    public static String gunTypeOf(ItemStack gun) {
        Object index = gunIndexOf(gun);
        if (index == null || getGunType == null) {
            return null;
        }
        try {
            Object type = getGunType.invoke(index);
            return type instanceof String value ? value : null;
        } catch (ReflectiveOperationException e) {
            logFailure(e);
            return null;
        }
    }

    /**
     * @return the calibre the gun needs, or null when the stack is not a TACZ gun (or has no index)
     */
    @Nullable
    public static ResourceLocation ammoIdOf(ItemStack gun) {
        Object gunData = gunDataOf(gun);
        if (gunData == null || getAmmoId == null) {
            return null;
        }
        try {
            Object ammoId = getAmmoId.invoke(gunData);
            return ammoId instanceof ResourceLocation id ? id : null;
        } catch (ReflectiveOperationException e) {
            logFailure(e);
            return null;
        }
    }

    /**
     * @return the magazine size including the extended magazine attachment, or 0 when unknown
     */
    public static int magazineSize(ItemStack gun, @Nullable Object gunData) {
        if (getAmmoCountWithAttachment == null || gunData == null) {
            return 0;
        }
        try {
            Object size = getAmmoCountWithAttachment.invoke(null, gun, gunData);
            return size instanceof Integer value ? value : 0;
        } catch (ReflectiveOperationException e) {
            logFailure(e);
            return 0;
        }
    }

    public static int currentAmmo(ItemStack gun) {
        CompoundTag tag = gun.getTag();
        return tag == null ? 0 : tag.getInt(GUN_CURRENT_AMMO_COUNT_TAG);
    }

    @Nullable
    private static ResourceLocation gunIdOf(ItemStack gun) {
        CompoundTag tag = gun.getTag();
        if (tag == null) {
            return null;
        }
        String gunId = tag.getString(GUN_ID_TAG);
        return gunId.isEmpty() ? null : ResourceLocation.tryParse(gunId);
    }

    @Nullable
    private static Class<?> findClass(String name) {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException e) {
            logFailure(e);
            return null;
        }
    }

    @Nullable
    private static Method findMethod(@Nullable Class<?> owner, String name, Class<?>... parameters) {
        if (owner == null) {
            return null;
        }
        try {
            return owner.getMethod(name, parameters);
        } catch (NoSuchMethodException e) {
            logFailure(e);
            return null;
        }
    }

    private static String ready(@Nullable Object member) {
        return member == null ? "missing" : "ok";
    }

    private static void logFailure(ReflectiveOperationException e) {
        if (!failureLogged) {
            failureLogged = true;
            LOGGER.error("SBW Ammo for TACZ could not reach a TACZ method; check the TACZ version", e);
        }
    }
}
