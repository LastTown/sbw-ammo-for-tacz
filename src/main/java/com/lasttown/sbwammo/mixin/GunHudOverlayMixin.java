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
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

/**
 * Feeds TACZ's own spare ammo counter with the SBW ammo the held gun uses.
 * <p>
 * {@code GunHudOverlay} fills its {@code cacheInventoryAmmoCount} from TACZ ammo items only, then draws it
 * next to the magazine count. Rewriting that field right after it is filled makes TACZ's own counter show the
 * SBW rounds, so no overlay is needed.
 */
@Mixin(targets = "com.tacz.guns.client.gui.overlay.GunHudOverlay", remap = false)
public class GunHudOverlayMixin {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String CACHE_FIELD = "cacheInventoryAmmoCount";
    private static final int MAX_DISPLAY_COUNT = 9999;

    private static long lastRefresh = -1L;
    private static int cachedCount = 0;
    private static Field cacheField;
    private static boolean fieldFailureLogged;

    @Inject(method = "render", require = 0, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lcom/tacz/guns/client/gui/overlay/GunHudOverlay;handleCacheCount"
                    + "(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/item/ItemStack;"
                    + "Lcom/tacz/guns/resource/pojo/data/gun/GunData;"
                    + "Lcom/tacz/guns/api/item/IGun;Z)V"))
    private void sbwammo$countSbwAmmo(ForgeGui gui, GuiGraphics graphics, float partialTick, int width,
                                      int height, CallbackInfo ci) {
        refreshCountAndStore();
    }

    /** The same point for TACZ builds whose handleCacheCount takes no useInventoryAmmo flag. */
    @Inject(method = "render", require = 0, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lcom/tacz/guns/client/gui/overlay/GunHudOverlay;handleCacheCount"
                    + "(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/item/ItemStack;"
                    + "Lcom/tacz/guns/resource/pojo/data/gun/GunData;"
                    + "Lcom/tacz/guns/api/item/IGun;)V"))
    private void sbwammo$countSbwAmmoShort(ForgeGui gui, GuiGraphics graphics, float partialTick, int width,
                                           int height, CallbackInfo ci) {
        refreshCountAndStore();
    }

    private static void refreshCountAndStore() {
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
        // Scanning the inventory is not free: refresh the count the way TACZ refreshes its own, every 50 ms.
        long now = player.level().getGameTime();
        if (lastRefresh < 0 || now != lastRefresh) {
            lastRefresh = now;
            cachedCount = Math.min(SbwReserve.peek(player, type) + SbwAmmoItems.count(player, type),
                    MAX_DISPLAY_COUNT);
        }
        storeCount(cachedCount);
    }

    private static void storeCount(int count) {
        try {
            if (cacheField == null) {
                cacheField = Class.forName("com.tacz.guns.client.gui.overlay.GunHudOverlay")
                        .getDeclaredField(CACHE_FIELD);
                cacheField.setAccessible(true);
            }
            cacheField.setInt(null, count);
        } catch (Throwable e) {
            if (!fieldFailureLogged) {
                fieldFailureLogged = true;
                LOGGER.error("SBW Ammo for TACZ could not write TACZ's spare ammo counter", e);
            }
        }
    }
}
