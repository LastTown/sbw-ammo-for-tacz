package com.lasttown.sbwammo.mixin;

import com.lasttown.sbwammo.SbwAmmoHooks;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets a reload start when the player carries no TACZ ammo item but does have SBW reserve ammo.
 */
@Mixin(targets = "com.tacz.guns.api.item.gun.AbstractGunItem", remap = false)
public abstract class AbstractGunItemMixin {
    @Shadow
    public abstract boolean useInventoryAmmo(ItemStack gun);

    @Inject(method = "canReload", at = @At("RETURN"), cancellable = true)
    private void sbwammo$canReload(LivingEntity shooter, ItemStack gunItem, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) {
            return;
        }
        // Guns that read ammo straight from the inventory never reload at all.
        if (this.useInventoryAmmo(gunItem)) {
            return;
        }
        if (SbwAmmoHooks.canReloadFromReserve(shooter, gunItem)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "hasInventoryAmmo", at = @At("RETURN"), cancellable = true)
    private void sbwammo$hasInventoryAmmo(LivingEntity shooter, ItemStack gun, boolean needCheckAmmo, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) {
            return;
        }
        if (SbwAmmoHooks.reserveAmmo(shooter, gun) > 0) {
            cir.setReturnValue(true);
        }
    }
}
