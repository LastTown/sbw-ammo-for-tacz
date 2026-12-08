package com.lasttown.sbwammo.mixin;

import com.lasttown.sbwammo.SbwAmmoConfig;
import com.lasttown.sbwammo.SbwAmmoHooks;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Every round a gun takes from the player passes through this API: once when a reload finishes, and once
 * per shot for guns that read ammo from the inventory. Whatever TACZ does not find there comes from SBW.
 */
@Mixin(targets = "com.tacz.guns.item.ModernKineticGunScriptAPI", remap = false)
public abstract class ModernKineticGunScriptAPIMixin {
    @Shadow
    private LivingEntity shooter;

    @Shadow
    private ItemStack itemStack;

    /**
     * With {@code sbwAmmoFirst} on, SBW ammo is spent before TACZ ammo items - as long as it covers the
     * whole request, so that no round is wasted when the reserve runs low.
     */
    @Inject(method = "consumeAmmoFromPlayer", at = @At("HEAD"), cancellable = true)
    private void sbwammo$consumeFromSbwFirst(int neededAmount, CallbackInfoReturnable<Integer> cir) {
        if (!SbwAmmoConfig.sbwFirst()) {
            return;
        }
        if (SbwAmmoHooks.availableAmmo(this.shooter, this.itemStack) < neededAmount) {
            return;
        }
        int taken = SbwAmmoHooks.takeAmmo(this.shooter, this.itemStack, neededAmount);
        if (taken > 0) {
            cir.setReturnValue(taken);
        }
    }

    /**
     * Otherwise TACZ ammo items go first, and SBW covers the rest.
     */
    @Inject(method = "consumeAmmoFromPlayer", at = @At("RETURN"), cancellable = true)
    private void sbwammo$consumeRemainingFromSbw(int neededAmount, CallbackInfoReturnable<Integer> cir) {
        int consumed = cir.getReturnValue();
        if (consumed >= neededAmount) {
            return;
        }
        int taken = SbwAmmoHooks.takeAmmo(this.shooter, this.itemStack, neededAmount - consumed);
        if (taken > 0) {
            cir.setReturnValue(consumed + taken);
        }
    }

    /**
     * Keeps a round-by-round reload (shotguns, bolt-action rifles) going on SBW ammo.
     */
    @Inject(method = "hasAmmoToConsume", at = @At("RETURN"), cancellable = true)
    private void sbwammo$hasAmmoToConsume(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) {
            return;
        }
        if (SbwAmmoHooks.availableAmmo(this.shooter, this.itemStack) > 0) {
            cir.setReturnValue(true);
        }
    }
}
