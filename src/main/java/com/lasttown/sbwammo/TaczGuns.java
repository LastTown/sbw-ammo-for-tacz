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
 * few TACZ methods it needs through reflection. Every member is resolved once, at startup, and a
 * failure is logged instead of crashing, so a modpack with a mismatched TACZ only loses the feature.
 */
public final class TaczGuns {
    private static final Logger LOGGER = LogUtils.getLogger();

    // Keys from com.tacz.guns.api.item.nbt.GunItemDataAccessor.
    private static final String GUN_ID_TAG = "GunId";
    private static final String GUN_CURRENT_AMMO_COUNT_TAG = "GunCurrentAmmoCount";

    private static boolean available;
    private static boolean failureLogged;

    private static Method getCommonGunIndex;
    private static Method getGunData;
    private static Method getAmmoId;
    private static Method getAmmoCountWithAttachment;

    private TaczGuns() {}

    public static void load() {
        try {
            Class<?> gunDataClass = Class.forName("com.tacz.guns.resource.pojo.data.gun.GunData");
            getCommonGunIndex = Class.forName("com.tacz.guns.api.TimelessAPI")
                    .getMethod("getCommonGunIndex", ResourceLocation.class);
            getGunData = Class.forName("com.tacz.guns.resource.index.CommonGunIndex")
                    .getMethod("getGunData");
            getAmmoId = gunDataClass.getMethod("getAmmoId");
            getAmmoCountWithAttachment = Class.forName("com.tacz.guns.util.AttachmentDataUtils")
                    .getMethod("getAmmoCountWithAttachment", ItemStack.class, gunDataClass);
            available = true;
        } catch (ReflectiveOperationException e) {
            available = false;
            LOGGER.error("SBW Ammo for TACZ could not read TACZ's gun API; TACZ guns will keep using TACZ ammo", e);
        }
    }

    /**
     * @return the calibre the gun needs, or null when the stack is not a TACZ gun (or has no index)
     */
    @Nullable
    public static ResourceLocation ammoIdOf(ItemStack gun) {
        Object gunData = gunDataOf(gun);
        if (gunData == null) {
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
     * @return the gun's data (magazine size, calibre, ...), or null when TACZ does not know the gun
     */
    @Nullable
    public static Object gunDataOf(ItemStack gun) {
        if (!available) {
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
            return getGunData.invoke(optional.get());
        } catch (ReflectiveOperationException e) {
            logFailure(e);
            return null;
        }
    }

    /**
     * @return the magazine size including the extended magazine attachment, or 0 when unknown
     */
    public static int magazineSize(ItemStack gun, @Nullable Object gunData) {
        if (!available || gunData == null) {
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

    private static void logFailure(ReflectiveOperationException e) {
        if (!failureLogged) {
            failureLogged = true;
            LOGGER.error("SBW Ammo for TACZ failed to read a TACZ gun; check the TACZ version", e);
        }
    }
}
