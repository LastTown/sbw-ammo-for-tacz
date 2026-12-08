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
 * Superb Warfare's ammo items ({@code superbwarfare:rifle_ammo} and the like), spent straight from the
 * inventory.
 * <p>
 * SBW itself turns these items into reserve ammo when they are right-clicked; this class shrinks the stacks
 * instead so a TACZ gun can use them, without going through the reserve. One item is worth
 * {@code AmmoSupplierItem#ammoToAdd} rounds (1 for a plain ammo item, 30 for a {@code *_ammo_box}).
 */
public final class SbwAmmoItems {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static boolean available;
    private static boolean failureLogged;
    private static Method getType;
    private static Method getAmmoToAdd;

    private SbwAmmoItems() {}

    public static void load() {
        Class<?> supplier = findClass("com.atsuishio.superbwarfare.item.ammo.AmmoSupplierItem");
        getType = findMethod(supplier, "getType");
        getAmmoToAdd = findMethod(supplier, "getAmmoToAdd");
        available = supplier != null && getType != null && getAmmoToAdd != null;
        LOGGER.info("SBW Ammo for TACZ: Superb Warfare ammo items ready={} (type {}, rounds {})",
                available, ready(getType), ready(getAmmoToAdd));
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
                if (isOfType(stack, type)) {
                    total += roundsPerItem(stack) * stack.getCount();
                }
            }
            return total;
        }).orElse(0);
    }

    /**
     * Shrinks ammo items until {@code rounds} rounds are covered. A stack worth more than what is still
     * needed is spent whole and its extra rounds go to the reserve, so no round is lost.
     *
     * @return how many rounds were spent
     */
    public static int spend(Player player, SbwType type, int rounds) {
        if (rounds <= 0 || player.level().isClientSide()) {
            return 0;
        }
        int[] spent = {0};
        player.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(handler -> {
            for (int slot = 0; slot < handler.getSlots() && spent[0] < rounds; slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (!isOfType(stack, type)) {
                    continue;
                }
                int perItem = roundsPerItem(stack);
                if (perItem <= 0) {
                    continue;
                }
                int items = Math.min(stack.getCount(), (rounds - spent[0] + perItem - 1) / perItem);
                handler.extractItem(slot, items, false);
                spent[0] += items * perItem;
            }
        });
        int surplus = spent[0] - rounds;
        if (surplus > 0 && !SbwReserve.give(player, type, surplus)) {
            // The reserve cannot take the extra rounds; they are simply gone, like a half-used box.
            spent[0] -= surplus;
        }
        return Math.min(spent[0], rounds);
    }

    private static boolean isOfType(ItemStack stack, SbwType type) {
        return !stack.isEmpty() && typeOf(stack) == type;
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
        return isAmmoBox(stack) ? 30 : 1;
    }

    private static boolean isAmmoBox(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().endsWith("_ammo_box");
    }

    /**
     * Last resort when the item class could not be read: SBW names its ammo items after their type.
     */
    @Nullable
    private static SbwType typeFromId(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!"superbwarfare".equals(id.getNamespace())) {
            return null;
        }
        String path = id.getPath();
        if (path.endsWith("_ammo_box")) {
            return SbwType.byName(path.substring(0, path.length() - "_ammo_box".length()));
        }
        if (path.endsWith("_ammo")) {
            return SbwType.byName(path.substring(0, path.length() - "_ammo".length()));
        }
        return null;
    }

    @Nullable
    private static Class<?> findClass(String name) {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException e) {
            logFailure(e);
            return null;
        }
    }

    @Nullable
    private static Method findMethod(@Nullable Class<?> owner, String name) {
        if (owner == null) {
            return null;
        }
        try {
            return owner.getMethod(name);
        } catch (NoSuchMethodException e) {
            logFailure(e);
            return null;
        }
    }

    private static String ready(@Nullable Object member) {
        return member == null ? "missing" : "ok";
    }

    private static void logFailure(ReflectiveOperationException e) {
        if (!failureLogged) {
            failureLogged = true;
            LOGGER.warn("SBW Ammo for TACZ cannot read a Superb Warfare ammo item by type; "
                    + "falling back on item ids", e);
        }
    }
}
