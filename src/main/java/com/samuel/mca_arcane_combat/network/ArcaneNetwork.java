package com.samuel.mca_arcane_combat.network;

import com.samuel.mca_arcane_combat.McaArcaneCombat;
import com.samuel.mca_arcane_combat.magic.SpellcasterCapability;
import com.samuel.mca_arcane_combat.menu.ArcaneMenuRegistry;
import com.samuel.mca_arcane_combat.menu.ResidentSpellbookMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

import java.util.function.Supplier;

public final class ArcaneNetwork {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(McaArcaneCombat.MOD_ID, "main"),
            () -> VERSION, VERSION::equals, VERSION::equals);
    private static boolean registered;
    private ArcaneNetwork() {}

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(OpenResidentSlotPacket.class, 0)
                .encoder((msg, buf) -> buf.writeVarInt(msg.entityId))
                .decoder(buf -> new OpenResidentSlotPacket(buf.readVarInt()))
                .consumerMainThread(OpenResidentSlotPacket::handle)
                .add();
    }

    public static void openRequest(int entityId) {
        CHANNEL.sendToServer(new OpenResidentSlotPacket(entityId));
    }

    public record OpenResidentSlotPacket(int entityId) {
        private static void handle(OpenResidentSlotPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer sender = context.getSender();
            if (sender != null) {
                Entity target = sender.level().getEntity(packet.entityId);
                if (target != null && target.isAlive() && SpellcasterCapability.isMcaResident(target)
                        && target.distanceToSqr(sender) <= 64.0D
                        && target.getCapability(SpellcasterCapability.DATA).isPresent()) {
                    NetworkHooks.openScreen(sender, new SimpleMenuProvider(
                            (id, inventory, player) -> new ResidentSpellbookMenu(id, inventory, target.getId()),
                            target.getDisplayName()), buf -> buf.writeVarInt(target.getId()));
                }
            }
            context.setPacketHandled(true);
        }
    }
}
