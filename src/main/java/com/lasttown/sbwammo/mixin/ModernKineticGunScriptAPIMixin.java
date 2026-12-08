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
 * Every round a gun needs passes through this API: once when a reload finishes, and once per shot for
 * guns that read ammo from the inventory. Whatever TACZ could not take there comes from SBW.
 */
@Mixin(targets = "com.tacz.guns.item.ModernKineticGunScriptAPI", remap = false)
public abstract class ModernKineticGunScriptAPIMixin {
    @Shadow
    private LivingEntity shooter;

    @Shadow
    private ItemStack itemStack;

    @Inject(method = "consumeAmmoFromPlayer", at = @At("RETURN"), cancellable = true)
    private void sbwammo$consumeAmmoFromPlayer(int neededAmount, CallbackInfoReturnable<Integer> cir) {
        int consumed = cir.getReturnValue();
        if (consumed >= neededAmount) {
            return;
        }
        int fromReserve = SbwAmmoHooks.takeFromReserve(this.shooter, this.itemStack, neededAmount - consumed);
        if (fromReserve > 0) {
            cir.setReturnValue(consumed + fromReserve);
        }
    }

    @Inject(method = "hasAmmoToConsume", at = @At("RETURN"), cancellable = true)
    private void sbwammo$hasAmmoToConsume(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) {
            return;
        }
        if (SbwAmmoHooks.reserveAmmo(this.shooter, this.itemStack) > 0) {
            cir.setReturnValue(true);
        }
    }
}
