package com.samuel.mca_arcane_combat.menu;

import com.samuel.mca_arcane_combat.magic.ArmorPersistence;
import com.samuel.mca_arcane_combat.magic.SpellcasterCapability;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class ResidentSpellbookMenu extends AbstractContainerMenu {
    private final int residentId;
    private final SimpleContainer arcaneSlot = new SimpleContainer(1);
    private final Player player;
    private static final EquipmentSlot[] EQUIPMENT = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
    };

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

        // Real resident equipment slots: these are backed directly by Mob equipment,
        // not by a second inventory, so items cannot be duplicated by the GUI.
        addEquipmentSlot(EquipmentSlot.HEAD, 8, 26);
        addEquipmentSlot(EquipmentSlot.CHEST, 8, 44);
        addEquipmentSlot(EquipmentSlot.LEGS, 8, 62);
        addEquipmentSlot(EquipmentSlot.FEET, 8, 80);
        addEquipmentSlot(EquipmentSlot.MAINHAND, 134, 35);
        addEquipmentSlot(EquipmentSlot.OFFHAND, 134, 53);

        this.addSlot(new Slot(arcaneSlot, 0, 80, 44) {
            @Override public boolean mayPlace(ItemStack stack) {
                ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
                return key != null && (key.getPath().contains("spellbook") || key.getPath().contains("spell_book"));
            }
            @Override public void setChanged() {
                super.setChanged();
                if (!player.level().isClientSide) saveSlot();
            }
        });

        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 139 + row * 18));
        for (int col = 0; col < 9; col++)
            addSlot(new Slot(inventory, col, 8 + col * 18, 197));
    }

    private Mob getResident() {
        Entity entity = player.level().getEntity(residentId);
        return entity instanceof Mob mob && SpellcasterCapability.isMcaResident(mob) ? mob : null;
    }

    private void addEquipmentSlot(EquipmentSlot equipmentSlot, int x, int y) {
        this.addSlot(new Slot(new SimpleContainer(1), 0, x, y) {
            @Override public ItemStack getItem() {
                Mob resident = getResident();
                return resident == null ? ItemStack.EMPTY : resident.getItemBySlot(equipmentSlot);
            }
            @Override public boolean hasItem() { return !getItem().isEmpty(); }
            @Override public boolean mayPlace(ItemStack stack) {
                Mob resident = getResident();
                if (resident == null || stack.isEmpty()) return false;
                if (ArmorPersistence.isArmorSlot(equipmentSlot))
                    return stack.getItem().canEquip(stack, equipmentSlot, resident);
                return true;
            }
            @Override public void set(ItemStack stack) {
                Mob resident = getResident();
                if (resident == null || player.level().isClientSide) return;
                if (ArmorPersistence.isArmorSlot(equipmentSlot))
                    ArmorPersistence.release(resident, equipmentSlot);
                resident.setItemSlot(equipmentSlot, stack.copy());
                if (ArmorPersistence.isArmorSlot(equipmentSlot) && !stack.isEmpty())
                    ArmorPersistence.protect(resident, equipmentSlot);
                setChanged();
            }
            @Override public ItemStack remove(int amount) {
                ItemStack current = getItem();
                if (current.isEmpty() || amount <= 0) return ItemStack.EMPTY;
                ItemStack removed = current.copy();
                removed.setCount(Math.min(amount, current.getCount()));
                ItemStack remainder = current.copy();
                remainder.shrink(removed.getCount());
                set(remainder);
                return removed;
            }
            @Override public void setChanged() {
                super.setChanged();
                Mob resident = getResident();
                if (resident != null) resident.getEntityData().set(net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN == null ? null : null, false);
            }
            @Override public int getMaxStackSize() { return 1; }
            @Override public int getMaxStackSize(ItemStack stack) { return 1; }
        });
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
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack original = slot.getItem();
        ItemStack copy = original.copy();
        if (index == 6) {
            if (!moveItemStackTo(original, 7, 43, true)) return ItemStack.EMPTY;
        } else if (index >= 7) {
            boolean moved = false;
            for (int equipment = 0; equipment < 6; equipment++) {
                Slot target = slots.get(equipment);
                if (target.mayPlace(original) && !target.hasItem()) {
                    ItemStack one = original.copy();
                    one.setCount(1);
                    target.set(one);
                    original.shrink(1);
                    moved = true;
                    break;
                }
            }
            if (!moved && slot.mayPlace(original))
                moved = moveItemStackTo(original, 6, 7, false);
            if (!moved) return ItemStack.EMPTY;
        } else {
            if (!moveItemStackTo(original, 7, 43, true)) return ItemStack.EMPTY;
        }
        if (original.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        if (original.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, original);
        return copy;
    }

    @Override public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) saveSlot();
    }
}
