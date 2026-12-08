package com.lasttown.sbwammo;

import com.lasttown.sbwammo.AmmoMapping.SbwType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

/**
 * Adds the SBW ammo a gun would use to its tooltip, since TACZ's own counters only know TACZ ammo.
 */
public final class SbwAmmoTooltip {
    private SbwAmmoTooltip() {}

    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) {
            return;
        }
        SbwType type = SbwAmmoHooks.sbwTypeForGun(stack);
        if (type == null) {
            return;
        }
        Player player = event.getEntity();
        if (player != null) {
            event.getToolTip().add(Component.literal("SBW ammo: " + type
                    + ", " + (SbwReserve.peek(player, type) + SbwAmmoItems.count(player, type)) + " rounds")
                    .withStyle(ChatFormatting.AQUA));
        } else {
            event.getToolTip().add(Component.literal("SBW ammo: " + type)
                    .withStyle(ChatFormatting.AQUA));
        }
    }
}
