package com.samuel.mca_arcane_combat.magic;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Lets a player equip an MCA resident directly by right-clicking it while
 * holding an armor piece. Replaced armor is returned to the player's inventory.
 */
@Mod.EventBusSubscriber(modid = "mca_arcane_combat", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ResidentArmorInteraction {
    private ResidentArmorInteraction() {}

    @SubscribeEvent
    public static void onResidentInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        if (!(event.getTarget() instanceof Mob resident)
                || !SpellcasterCapability.isMcaResident(resident)) return;

        ItemStack held = event.getItemStack();
        if (!(held.getItem() instanceof ArmorItem armor)) return;

        EquipmentSlot slot = armor.getEquipmentSlot();
        if (slot != EquipmentSlot.HEAD && slot != EquipmentSlot.CHEST
                && slot != EquipmentSlot.LEGS && slot != EquipmentSlot.FEET) return;

        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        if (event.getLevel().isClientSide()) return;

        Player player = event.getEntity();
        ItemStack replacement = held.copy();
        replacement.setCount(1);
        ItemStack previous = resident.getItemBySlot(slot);

        resident.setItemSlot(slot, replacement);
        held.shrink(1);
        if (!previous.isEmpty() && !player.getInventory().add(previous)) {
            player.drop(previous, false);
        }
        resident.playSound(SoundEvents.ARMOR_EQUIP_GENERIC, 0.8F, 1.0F);
    }
}
