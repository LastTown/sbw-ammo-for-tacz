package com.lasttown.sbwammo;

import com.lasttown.sbwammo.AmmoMapping.SbwType;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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

    private static final ResourceLocation STORED_AMMO_BOX = new ResourceLocation("superbwarfare", "ammo_box");

    // Methods are resolved on the item's own class one by one, so the receiver always matches.
    private static final Map<Item, Method> TYPE_METHODS = new HashMap<>();
    private static final Map<Item, Method> ROUND_METHODS = new HashMap<>();

    private static boolean available;
    private static boolean failureLogged;

    private SbwAmmoItems() {}

    public static void load() {
        available = findItemClass() != null;
        LOGGER.info("SBW Ammo for TACZ: Superb Warfare ammo items ready={}", available);
        if (!available) {
            LOGGER.error("SBW Ammo for TACZ could not read Superb Warfare's ammo items "
                    + "(0.8.x is required)");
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
                if (isStoredAmmoBox(stack)) {
                    total += storedBoxRounds(stack, type);
                } else if (isOfType(stack, type)) {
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
                if (isStoredAmmoBox(stack)) {
                    spent[0] += consumeStoredBox(stack, type, rounds - spent[0]);
                    continue;
                }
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

    /**
     * @return the rounds the player carries in ammo items of that type, generic ammo boxes left out
     */
    public static int itemCount(Player player, SbwType type) {
        return player.getCapability(ForgeCapabilities.ITEM_HANDLER).map(handler -> {
            int total = 0;
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (!isStoredAmmoBox(stack) && isOfType(stack, type)) {
                    total += roundsPerItem(stack) * stack.getCount();
                }
            }
            return total;
        }).orElse(0);
    }

    /**
     * @return the rounds the player carries in generic ammo boxes, for that type
     */
    public static int boxCount(Player player, SbwType type) {
        return player.getCapability(ForgeCapabilities.ITEM_HANDLER).map(handler -> {
            int total = 0;
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (isStoredAmmoBox(stack)) {
                    total += storedBoxRounds(stack, type);
                }
            }
            return total;
        }).orElse(0);
    }

    /**
     * @return one line per SBW ammo item in the player's inventory, for {@code /sbwammo inventory}
     */
    public static List<String> describe(Player player) {
        List<String> lines = new ArrayList<>();
        player.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(handler -> {
            for (int slot = 0; slot < handler.getSlots() && lines.size() < 10; slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                if (isStoredAmmoBox(stack)) {
                    CompoundTag tag = stack.getTag();
                    lines.add("box " + idOf(stack) + " " + (tag == null ? "{}" : tag));
                } else if (isOfType(stack, typeOf(stack))) {
                    lines.add(idOf(stack) + " x" + stack.getCount() + " -> " + typeOf(stack)
                            + ", " + roundsPerItem(stack) + " rounds each");
                }
            }
        });
        return lines;
    }

    private static String idOf(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static boolean isOfType(ItemStack stack, SbwType type) {
        return !stack.isEmpty() && type != null && typeOf(stack) == type;
    }

    /**
     * SBW's generic {@code superbwarfare:ammo_box} keeps rounds of every type in its own NBT instead of
     * being right-clicked into the reserve.
     */
    private static boolean isStoredAmmoBox(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.equals(STORED_AMMO_BOX) || "AmmoBoxItem".equals(stack.getItem().getClass().getSimpleName());
    }

    /**
     * @return the NBT key the box keeps rounds of that type under, or null when it holds none of them
     */
    @Nullable
    private static String storedBoxKey(ItemStack box, SbwType type) {
        CompoundTag tag = box.getTag();
        if (tag == null) {
            return null;
        }
        // "Type" is the selected ammo type, or "All" once the box was emptied.
        String selected = tag.getString("Type");
        if (!selected.isEmpty() && !"All".equalsIgnoreCase(selected) && !matchesTypeName(selected, type)) {
            return null;
        }
        if (tag.contains(type.serializationName(), Tag.TAG_INT)) {
            return type.serializationName();
        }
        for (String key : tag.getAllKeys()) {
            if (tag.getTagType(key) == Tag.TAG_INT && matchesTypeName(key, type)) {
                return key;
            }
        }
        return null;
    }

    private static int storedBoxRounds(ItemStack box, SbwType type) {
        CompoundTag tag = box.getTag();
        String key = storedBoxKey(box, type);
        return tag == null || key == null ? 0 : Math.max(0, tag.getInt(key));
    }

    private static int consumeStoredBox(ItemStack box, SbwType type, int rounds) {
        String key = storedBoxKey(box, type);
        if (key == null) {
            return 0;
        }
        int available = storedBoxRounds(box, type);
        int take = Math.min(available, rounds);
        if (take <= 0) {
            return 0;
        }
        CompoundTag tag = box.getOrCreateTag();
        tag.putInt(key, available - take);
        return take;
    }

    /**
     * @return true when the value names that type: RifleAmmo, rifle_ammo, RIFLE and so on all match RIFLE
     */
    private static boolean matchesTypeName(String value, SbwType type) {
        String normalized = value.toLowerCase(Locale.ROOT).replace("_", "").replace("ammo", "");
        return normalized.equals(type.name().toLowerCase(Locale.ROOT));
    }

    @Nullable
    private static SbwType typeOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        Method method = TYPE_METHODS.computeIfAbsent(stack.getItem(), item -> findMethod(item, "getType"));
        if (method != null) {
            try {
                return SbwReserve.typeOf(method.invoke(stack.getItem()));
            } catch (Throwable e) {
                logFailure(e);
            }
        }
        return typeFromId(stack);
    }

    private static int roundsPerItem(ItemStack stack) {
        Method method = ROUND_METHODS.computeIfAbsent(stack.getItem(), item -> findMethod(item, "getAmmoToAdd"));
        if (method != null) {
            try {
                Object amount = method.invoke(stack.getItem());
                if (amount instanceof Integer value && value > 0) {
                    return value;
                }
            } catch (Throwable e) {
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
    private static Class<?> findItemClass() {
        try {
            return Class.forName("com.atsuishio.superbwarfare.item.ammo.AmmoSupplierItem");
        } catch (Throwable e) {
            logFailure(e);
            return null;
        }
    }

    @Nullable
    private static Method findMethod(Item item, String name) {
        try {
            return item.getClass().getMethod(name);
        } catch (Throwable e) {
            return null;
        }
    }

    private static void logFailure(Throwable e) {
        if (!failureLogged) {
            failureLogged = true;
            LOGGER.warn("SBW Ammo for TACZ cannot read a Superb Warfare ammo item by type; "
                    + "falling back on item ids", e);
        }
    }
}
