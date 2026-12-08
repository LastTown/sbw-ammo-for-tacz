package com.lasttown.sbwammo;

import com.lasttown.sbwammo.AmmoMapping.SbwType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * The decisions the mixins ask for: which SBW reserve a TACZ gun uses, how much is left in it, and
 * how much of it a reload or a shot should spend.
 */
public final class SbwAmmoHooks {
    private SbwAmmoHooks() {}

    /**
     * TACZ ammo items are spent first: the reserve is only there for guns that found nothing in the
     * inventory. Creative players reload and shoot for free, so their reserve stays untouched.
     */
    public static boolean canReloadFromReserve(LivingEntity shooter, ItemStack gun) {
        if (!(shooter instanceof Player player) || player.isCreative()) {
            return false;
        }
        SbwType type = sbwTypeForGun(gun);
        if (type == null) {
            return false;
        }
        int magazineSize = TaczGuns.magazineSize(gun, TaczGuns.gunDataOf(gun));
        // A full magazine has nothing to reload; an unknown size must not block the feature.
        if (magazineSize > 0 && TaczGuns.currentAmmo(gun) >= magazineSize) {
            return false;
        }
        return SbwReserve.peek(player, type) > 0;
    }

    public static int reserveAmmo(LivingEntity shooter, ItemStack gun) {
        if (!(shooter instanceof Player player)) {
            return 0;
        }
        SbwType type = sbwTypeForGun(gun);
        return type == null ? 0 : SbwReserve.peek(player, type);
    }

    /**
     * @return how many of the rounds TACZ could not find in the inventory were taken from the reserve
     */
    public static int takeFromReserve(LivingEntity shooter, ItemStack gun, int amount) {
        if (amount <= 0 || !(shooter instanceof Player player) || player.isCreative()) {
            return 0;
        }
        SbwType type = sbwTypeForGun(gun);
        return type == null ? 0 : SbwReserve.take(player, type, amount);
    }

    /**
     * @return the SBW reserve this gun draws from, or null when the calibre is not mapped
     */
    @Nullable
    public static SbwType sbwTypeForGun(ItemStack gun) {
        ResourceLocation ammoId = TaczGuns.ammoIdOf(gun);
        return ammoId == null ? null : AmmoMapping.sbwTypeFor(ammoId);
    }
}
