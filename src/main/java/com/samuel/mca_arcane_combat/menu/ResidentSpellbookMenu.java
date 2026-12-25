package com.samuel.mca_arcane_combat.menu;

import com.samuel.mca_arcane_combat.magic.SpellcasterCapability;
import com.samuel.mca_arcane_combat.magic.SpellcasterData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.SimpleContainer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;

public class ResidentSpellbookMenu extends AbstractContainerMenu {
    private final int residentId;
    private final SimpleContainer arcaneSlot = new SimpleContainer(1);
    private final Player player;

    public ResidentSpellbookMenu(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, inventory, data.readVarInt());
    }

    public ResidentSpellbookMenu(int id, Inventory inventory, int residentId) {
        super(ArcaneMenuRegistry.RESIDENT_SPELLBOOK.get(), id);
        this.residentId = residentId;
        this.player = inventory.player;
        if (!player.level().isClientSide) {
            Entity resident = player.level().getEntity(residentId);
            if (resident != null) resident.getCapability(SpellcasterCapability.DATA)
                    .ifPresent(data -> arcaneSlot.setItem(0, data.getSpellbook().copy()));
        }
        this.addSlot(new Slot(arcaneSlot, 0, 80, 35) {
            @Override public boolean mayPlace(ItemStack stack) {
                ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
                return key != null && (key.getPath().contains("spellbook") || key.getPath().contains("spell_book"));
            }
            @Override public void setChanged() {
                super.setChanged();
                if (!player.level().isClientSide) saveSlot();
            }
        });
        for (int row=0; row<3; row++) for (int col=0; col<9; col++)
            addSlot(new Slot(inventory, col + row*9 + 9, 8 + col*18, 84 + row*18));
        for (int col=0; col<9; col++) addSlot(new Slot(inventory, col, 8 + col*18, 142));
    }

    private void saveSlot() {
        Entity resident = player.level().getEntity(residentId);
        if (resident != null) resident.getCapability(SpellcasterCapability.DATA)
                .ifPresent(data -> data.setSpellbook(arcaneSlot.getItem(0)));
    }

    @Override public boolean stillValid(Player player) {
        Entity resident = player.level().getEntity(residentId);
        return resident != null && resident.isAlive()
                && SpellcasterCapability.isMcaResident(resident)
                && resident.distanceToSqr(player) <= 64.0D;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        ItemStack empty = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return empty;
        ItemStack original = slot.getItem();
        ItemStack copy = original.copy();
        if (index == 0) {
            if (!moveItemStackTo(original, 1, 37, true)) return empty;
        } else if (slot.mayPlace(original)) {
            if (!moveItemStackTo(original, 0, 1, false)) return empty;
        } else return empty;
        if (original.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        if (original.getCount() == copy.getCount()) return empty;
        slot.onTake(player, original);
        return copy;
    }

    @Override public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) saveSlot();
    }
}
