package com.samuel.mca_arcane_combat.command;

import com.mojang.brigadier.Command;
import com.samuel.mca_arcane_combat.magic.DuelManager;
import com.samuel.mca_arcane_combat.magic.SpellcasterCapability;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.commands.Commands;
import java.util.Comparator;

/** Fallback entry point to test friendly duels when MCA's interaction buttons are unavailable. */
@Mod.EventBusSubscriber(modid = "mca_arcane_combat", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ArcaneCommandRegistration {
    private ArcaneCommandRegistration() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("mca_arcane_combat")
                .then(Commands.literal("duel")
                        .executes(context -> startNearestDuel(context.getSource().getPlayerOrException()))));
    }

    private static int startNearestDuel(ServerPlayer player) {
        Mob resident = player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(8.0D),
                        mob -> mob.isAlive() && SpellcasterCapability.isMcaResident(mob))
                .stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        if (resident == null) {
            player.sendSystemMessage(Component.literal("No hay ningún residente de MCA válido a 8 bloques o menos."));
            return 0;
        }
        DuelManager.start(player, resident);
        return Command.SINGLE_SUCCESS;
    }
}
