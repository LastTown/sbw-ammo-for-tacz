package com.lasttown.sbwammo.mixin;

import com.lasttown.sbwammo.AmmoMapping.SbwType;
import com.lasttown.sbwammo.SbwAmmoHooks;
import com.lasttown.sbwammo.SbwAmmoItems;
import com.lasttown.sbwammo.SbwReserve;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws the SBW ammo the held gun uses next to TACZ's counter, which only counts TACZ ammo items.
 */
@Mixin(targets = "com.tacz.guns.client.gui.overlay.GunHudOverlay", remap = false)
public class GunHudOverlayMixin {
    @Inject(method = "render", at = @At("RETURN"), require = 0)
    private void sbwammo$render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height,
                                CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            return;
        }
        ItemStack gun = player.getMainHandItem();
        SbwType type = SbwAmmoHooks.sbwTypeForGun(gun);
        if (type == null) {
            return;
        }
        int rounds = SbwReserve.peek(player, type) + SbwAmmoItems.count(player, type);
        String text = "SBW " + type + " " + rounds;
        graphics.pose().pushPose();
        graphics.pose().scale(0.8f, 0.8f, 1f);
        graphics.drawString(minecraft.font, text, (int) ((width - 117) / 0.8f), (int) ((height - 32) / 0.8f),
                0x55FFFF, false);
        graphics.pose().popPose();
    }
}
