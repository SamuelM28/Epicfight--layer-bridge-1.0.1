package com.samuel.mca_arcane_combat.network;

import com.samuel.mca_arcane_combat.McaArcaneCombat;
import com.samuel.mca_arcane_combat.magic.DuelManager;
import com.samuel.mca_arcane_combat.magic.SpellcasterCapability;
import com.samuel.mca_arcane_combat.menu.ArcaneMenuRegistry;
import com.samuel.mca_arcane_combat.menu.ResidentSpellbookMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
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
        CHANNEL.messageBuilder(StartDuelPacket.class, 1)
                .encoder((msg, buf) -> buf.writeVarInt(msg.entityId))
                .decoder(buf -> new StartDuelPacket(buf.readVarInt()))
                .consumerMainThread(StartDuelPacket::handle)
                .add();
        CHANNEL.messageBuilder(ClaimDuelRewardPacket.class, 2)
                .encoder((msg, buf) -> buf.writeUtf(msg.itemId, 256))
                .decoder(buf -> new ClaimDuelRewardPacket(buf.readUtf(256)))
                .consumerMainThread(ClaimDuelRewardPacket::handle)
                .add();
        CHANNEL.messageBuilder(OpenMcaInventoryPacket.class, 4)
                .encoder((msg, buf) -> buf.writeVarInt(msg.entityId))
                .decoder(buf -> new OpenMcaInventoryPacket(buf.readVarInt()))
                .consumerMainThread(OpenMcaInventoryPacket::handle)
                .add();
        CHANNEL.messageBuilder(OpenDuelRewardPacket.class, 3)
                .encoder((msg, buf) -> {})
                .decoder(buf -> new OpenDuelRewardPacket())
                .consumerMainThread((msg, contextSupplier) -> {
                    NetworkEvent.Context ctx = contextSupplier.get();
                    ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> com.samuel.mca_arcane_combat.client.DuelClientHandler.openRewardScreen()));
                    ctx.setPacketHandled(true);
                })
                .add();
    }

    public static void openRequest(int entityId) {
        CHANNEL.sendToServer(new OpenResidentSlotPacket(entityId));
    }

    public static void requestDuel(int entityId) {
        CHANNEL.sendToServer(new StartDuelPacket(entityId));
    }

    public static void openMcaInventory(int entityId) {
        CHANNEL.sendToServer(new OpenMcaInventoryPacket(entityId));
    }

    public static void claimDuelReward(String itemId) {
        CHANNEL.sendToServer(new ClaimDuelRewardPacket(itemId));
    }

    public static void openDuelReward(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenDuelRewardPacket());
    }

    public record StartDuelPacket(int entityId) {
        private static void handle(StartDuelPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer sender = context.getSender();
            if (sender != null) {
                Entity target = sender.level().getEntity(packet.entityId);
                if (target instanceof net.minecraft.world.entity.Mob mob) DuelManager.start(sender, mob);
            }
            context.setPacketHandled(true);
        }
    }

    public record ClaimDuelRewardPacket(String itemId) {
        private static void handle(ClaimDuelRewardPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer sender = context.getSender();
            if (sender != null) DuelManager.claimReward(sender, packet.itemId);
            context.setPacketHandled(true);
        }
    }

    public record OpenDuelRewardPacket() {}

    /** Opens MCA's own 27-slot resident inventory; no replacement menu or data copy. */
    public record OpenMcaInventoryPacket(int entityId) {
        private static void handle(OpenMcaInventoryPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer sender = context.getSender();
            if (sender != null) {
                Entity target = sender.level().getEntity(packet.entityId);
                if (target instanceof net.minecraft.world.MenuProvider provider
                        && target.isAlive()
                        && SpellcasterCapability.isMcaResident(target)
                        && target.distanceToSqr(sender) <= 64.0D) {
                    NetworkHooks.openScreen(sender, provider);
                }
            }
            context.setPacketHandled(true);
        }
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
