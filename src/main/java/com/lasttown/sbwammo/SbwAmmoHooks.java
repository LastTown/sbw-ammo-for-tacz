package com.lasttown.sbwammo;

import com.lasttown.sbwammo.AmmoMapping.SbwType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * The decisions the mixins ask for: which SBW ammo a TACZ gun uses, how much of it is left, and how much
 * a reload or a shot should spend.
 */
public final class SbwAmmoHooks {
    private SbwAmmoHooks() {}

    /**
     * Whether a reload may start on SBW ammo alone. Creative players reload for free, so their ammo stays
     * untouched, and a full magazine has nothing to reload.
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
        // An unknown magazine size must not block the feature.
        if (magazineSize > 0 && TaczGuns.currentAmmo(gun) >= magazineSize) {
            return false;
        }
        return availableAmmo(player, type) > 0;
    }

    /**
     * @return the rounds a gun can still take: the reserve plus the SBW ammo items the player carries
     */
    public static int availableAmmo(LivingEntity shooter, ItemStack gun) {
        if (!(shooter instanceof Player player)) {
            return 0;
        }
        SbwType type = sbwTypeForGun(gun);
        return type == null ? 0 : availableAmmo(player, type);
    }

    /**
     * Spends SBW ammo for a gun: the reserve first, then the ammo items the player carries.
     *
     * @return how many rounds were actually spent
     */
    public static int takeAmmo(LivingEntity shooter, ItemStack gun, int amount) {
        if (amount <= 0 || !(shooter instanceof Player player) || player.isCreative()) {
            return 0;
        }
        SbwType type = sbwTypeForGun(gun);
        if (type == null) {
            return 0;
        }
        int taken = SbwReserve.take(player, type, amount);
        int remaining = amount - taken;
        if (remaining > 0) {
            // Ammo items stay items: they are shrunk directly, no round goes through the reserve.
            taken += SbwAmmoItems.spend(player, type, remaining);
        }
        return taken;
    }

    /**
     * @return the SBW reserve this gun draws from, or null when the gun is not mapped
     */
    @Nullable
    public static SbwType sbwTypeForGun(ItemStack gun) {
        // The gun's category is the surest source: calibres come from gun packs and may be anything.
        SbwType type = AmmoMapping.sbwTypeForGunType(TaczGuns.gunTypeOf(gun));
        if (type != null) {
            return type;
        }
        ResourceLocation ammoId = TaczGuns.ammoIdOf(gun);
        return ammoId == null ? null : AmmoMapping.sbwTypeFor(ammoId);
    }

    private static int availableAmmo(Player player, SbwType type) {
        return SbwReserve.peek(player, type) + SbwAmmoItems.count(player, type);
    }
}
