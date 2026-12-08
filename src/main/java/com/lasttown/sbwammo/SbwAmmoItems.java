package com.lasttown.sbwammo;

import com.lasttown.sbwammo.AmmoMapping.SbwType;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.lang.reflect.Method;

/**
 * Superb Warfare's ammo items ({@code superbwarfare:rifle_ammo} and the like).
 * <p>
 * SBW keeps a per-player reserve that these items fill when they are right-clicked; this class lets TACZ
 * spend the items directly, by moving them into the reserve as they are needed. Each item is worth
 * {@code AmmoSupplierItem#ammoToAdd} rounds (1 for a plain ammo item, 30 for a "*_ammo_box").
 */
public final class SbwAmmoItems {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static boolean available;
    private static boolean failureLogged;
    private static Method getType;
    private static Method getAmmoToAdd;

    private SbwAmmoItems() {}

    public static void load() {
        try {
            Class<?> supplier = Class.forName("com.atsuishio.superbwarfare.item.ammo.AmmoSupplierItem");
            getType = supplier.getMethod("getType");
            getAmmoToAdd = supplier.getMethod("getAmmoToAdd");
            available = true;
        } catch (ReflectiveOperationException e) {
            available = false;
            LOGGER.warn("SBW Ammo for TACZ cannot read Superb Warfare's ammo items by type; "
                    + "falling back on item ids", e);
        }
    }

    public static boolean isAvailable() {
        return available;
    }

    /**
     * @return how many rounds the player carries as ammo items of that type
     */
    public static int count(Player player, SbwType type) {
        return player.getCapability(ForgeCapabilities.ITEM_HANDLER).map(handler -> {
            int total = 0;
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (typeOf(stack) == type) {
                    total += roundsPerItem(stack) * stack.getCount();
                }
            }
            return total;
        }).orElse(0);
    }

    /**
     * Moves ammo items into the player's SBW reserve until {@code rounds} rounds are covered, or nothing
     * is left to convert. An item worth more than what is still needed simply puts its whole value in the
     * reserve, so no round is lost.
     */
    public static void convertToReserve(Player player, SbwType type, int rounds) {
        if (rounds <= 0 || player.level().isClientSide()) {
            return;
        }
        player.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(handler -> {
            int remaining = rounds;
            for (int slot = 0; slot < handler.getSlots() && remaining > 0; slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (typeOf(stack) != type) {
                    continue;
                }
                int perItem = roundsPerItem(stack);
                if (perItem <= 0) {
                    continue;
                }
                int items = Math.min(stack.getCount(), (remaining + perItem - 1) / perItem);
                for (int i = 0; i < items; i++) {
                    // give() refuses when the reserve is at its configured limit: stop, the item stays.
                    if (!SbwReserve.give(player, type, perItem)) {
                        return;
                    }
                    handler.extractItem(slot, 1, false);
                }
                remaining -= items * perItem;
            }
        });
    }

    @Nullable
    private static SbwType typeOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (available) {
            try {
                return SbwReserve.typeOf(getType.invoke(stack.getItem()));
            } catch (ReflectiveOperationException e) {
                logFailure(e);
            }
        }
        return typeFromId(stack);
    }

    private static int roundsPerItem(ItemStack stack) {
        if (available) {
            try {
                Object amount = getAmmoToAdd.invoke(stack.getItem());
                if (amount instanceof Integer value && value > 0) {
                    return value;
                }
            } catch (ReflectiveOperationException e) {
                logFailure(e);
            }
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getPath().endsWith("_ammo_box") ? 30 : 1;
    }

    /**
     * Last resort when the item class could not be read: SBW's ammo items are named after their type.
     */
    @Nullable
    private static SbwType typeFromId(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!ResourceLocation.DEFAULT_NAMESPACE.equals(id.getNamespace())
                && !"superbwarfare".equals(id.getNamespace())) {
            return null;
        }
        String path = id.getPath();
        if (!path.endsWith("_ammo") && !path.endsWith("_ammo_box")) {
            return null;
        }
        return SbwType.byName(path.replace("_ammo_box", "").replace("_ammo", ""));
    }

    private static void logFailure(ReflectiveOperationException e) {
        if (!failureLogged) {
            failureLogged = true;
            LOGGER.error("SBW Ammo for TACZ failed to read a Superb Warfare ammo item", e);
        }
    }
}
