package com.lasttown.sbwammo;

import com.lasttown.sbwammo.AmmoMapping.SbwType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;

/**
 * {@code /sbwammo ammo}: says which SBW ammo the held gun uses and what is left, to check the mapping
 * and the hook in game.
 */
public final class SbwAmmoCommand {
    private SbwAmmoCommand() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(SbwAmmoForTacz.MOD_ID)
                .then(Commands.literal("ammo")
                        .executes(context -> report(context.getSource()))));
    }

    private static int report(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        ItemStack gun = player.getMainHandItem();
        ResourceLocation gunId = gun.hasTag() ? ResourceLocation.tryParse(gun.getTag().getString("GunId")) : null;
        String gunType = TaczGuns.gunTypeOf(gun);
        ResourceLocation ammoId = TaczGuns.ammoIdOf(gun);
        SbwType type = SbwAmmoHooks.sbwTypeForGun(gun);

        Component message;
        if (gunId == null) {
            message = Component.literal("SBW Ammo: no TACZ gun in your main hand."
                    + " Hooks: TACZ " + ready(TaczGuns.isAvailable())
                    + ", SBW reserve " + ready(SbwReserve.isAvailable())
                    + ", SBW items " + ready(SbwAmmoItems.isAvailable()));
        } else if (type == null) {
            message = Component.literal("SBW Ammo: " + gunId + " (type " + gunType + ", calibre " + ammoId
                    + ") is not mapped, this gun keeps TACZ ammo.");
        } else {
            message = Component.literal("SBW Ammo: " + gunId + " (type " + gunType + ", calibre " + ammoId
                    + ") -> " + type
                    + ", reserve " + SbwReserve.peek(player, type)
                    + ", ammo items " + SbwAmmoItems.count(player, type)
                    + ", magazine " + TaczGuns.currentAmmo(gun) + "/"
                    + TaczGuns.magazineSize(gun, TaczGuns.gunDataOf(gun)));
        }
        source.sendSuccess(() -> message, false);
        return 1;
    }

    private static String ready(boolean ready) {
        return ready ? "ok" : "missing";
    }
}
