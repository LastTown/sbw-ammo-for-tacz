package com.lasttown.sbwammo;

import com.lasttown.sbwammo.AmmoMapping.SbwType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;

import java.util.List;

/**
 * {@code /sbwammo ammo} tells which SBW ammo the held gun uses and what is left, and
 * {@code /sbwammo inventory} lists the SBW ammo items the player carries: the two things needed to see
 * why a reload finds no ammo.
 */
public final class SbwAmmoCommand {
    private SbwAmmoCommand() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(SbwAmmoForTacz.MOD_ID)
                .then(Commands.literal("ammo")
                        .executes(context -> reportAmmo(context.getSource())))
                .then(Commands.literal("inventory")
                        .executes(context -> reportInventory(context.getSource()))));
    }

    private static int reportAmmo(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        ItemStack gun = player.getMainHandItem();
        ResourceLocation gunId = gun.hasTag() ? ResourceLocation.tryParse(gun.getTag().getString("GunId")) : null;
        String gunType = TaczGuns.gunTypeOf(gun);
        ResourceLocation ammoId = TaczGuns.ammoIdOf(gun);
        SbwType type = SbwAmmoHooks.sbwTypeForGun(gun);

        if (gunId == null) {
            send(source, "SBW Ammo: no TACZ gun in your main hand."
                    + " Hooks: TACZ " + ready(TaczGuns.isAvailable())
                    + ", SBW reserve " + ready(SbwReserve.isAvailable())
                    + ", SBW items " + ready(SbwAmmoItems.isAvailable()));
            return 1;
        }
        if (type == null) {
            send(source, "SBW Ammo: " + gunId + " (type " + gunType + ", calibre " + ammoId
                    + ") is not mapped, this gun keeps TACZ ammo.");
            return 1;
        }
        send(source, "SBW Ammo: " + gunId + " (type " + gunType + ", calibre " + ammoId + ") -> " + type);
        send(source, "  reserve " + SbwReserve.peek(player, type)
                + ", ammo items " + SbwAmmoItems.itemCount(player, type)
                + ", ammo boxes " + SbwAmmoItems.boxCount(player, type)
                + ", magazine " + TaczGuns.currentAmmo(gun) + "/"
                + TaczGuns.magazineSize(gun, TaczGuns.gunDataOf(gun)));
        return 1;
    }

    private static int reportInventory(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        List<String> lines = SbwAmmoItems.describe(player);
        if (lines.isEmpty()) {
            send(source, "SBW Ammo: no SBW ammo item in your inventory.");
            return 1;
        }
        for (String line : lines) {
            send(source, "SBW Ammo: " + line);
        }
        return 1;
    }

    private static void send(CommandSourceStack source, String message) {
        source.sendSuccess(() -> Component.literal(message), false);
    }

    private static String ready(boolean ready) {
        return ready ? "ok" : "missing";
    }
}
