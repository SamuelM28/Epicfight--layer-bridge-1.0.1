package com.samuel.mca_arcane_combat.menu;

import com.samuel.mca_arcane_combat.magic.ArmorPersistence;
import com.samuel.mca_arcane_combat.magic.McaInventoryAccess;
import com.samuel.mca_arcane_combat.magic.InventoryMagicScanner;
import com.samuel.mca_arcane_combat.magic.SpellcasterCapability;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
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
    private static final int RESIDENT_INVENTORY_SLOTS = 27;
    private static final int EQUIPMENT_START = 0;
    private static final int SPELLBOOK_SLOT = 6;
    private static final int RESIDENT_INVENTORY_START = 7;
    private static final int PLAYER_INVENTORY_START = RESIDENT_INVENTORY_START + RESIDENT_INVENTORY_SLOTS;
    private static final int PLAYER_HOTBAR_START = PLAYER_INVENTORY_START + 27;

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

        addEquipmentSlot(EquipmentSlot.HEAD, 8, 35);
        addEquipmentSlot(EquipmentSlot.CHEST, 8, 53);
        addEquipmentSlot(EquipmentSlot.LEGS, 8, 71);
        addEquipmentSlot(EquipmentSlot.FEET, 8, 89);
        addEquipmentSlot(EquipmentSlot.MAINHAND, 200, 44);
        addEquipmentSlot(EquipmentSlot.OFFHAND, 200, 62);

        addSlot(new Slot(arcaneSlot, 0, 104, 53) {
            @Override public boolean mayPlace(ItemStack stack) {
                ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
                return key != null && (key.getPath().contains("spellbook") || key.getPath().contains("spell_book"));
            }
            @Override public void setChanged() {
                super.setChanged();
                if (!player.level().isClientSide) saveSlot();
            }
        });

        // Fixed slot count keeps client/server menu indices identical. Each slot is
        // a live view of MCA's own Container; no shadow inventory is created.
        for (int i = 0; i < RESIDENT_INVENTORY_SLOTS; i++) addResidentInventorySlot(i, 8 + (i % 9) * 18, 143 + (i / 9) * 18);

        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 210 + row * 18));
        for (int col = 0; col < 9; col++)
            addSlot(new Slot(inventory, col, 8 + col * 18, 268));
    }

    private Mob getResident() {
        Entity entity = player.level().getEntity(residentId);
        return entity instanceof Mob mob && SpellcasterCapability.isMcaResident(mob) ? mob : null;
    }

    private Container getResidentInventory() {
        return McaInventoryAccess.getInventory(getResident());
    }

    private void addEquipmentSlot(EquipmentSlot equipmentSlot, int x, int y) {
        addSlot(new Slot(new SimpleContainer(1), 0, x, y) {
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
                ItemStack previous = resident.getItemBySlot(equipmentSlot);
                boolean hasSpellbook = InventoryMagicScanner.scan(resident).hasUsableBook();
                if (ArmorPersistence.isArmorSlot(equipmentSlot)) ArmorPersistence.release(resident, equipmentSlot);
                ArmorPersistence.unlockEmpty(resident, equipmentSlot);
                resident.setItemSlot(equipmentSlot, stack.copy());
                if (ArmorPersistence.isArmorSlot(equipmentSlot) && !stack.isEmpty())
                    ArmorPersistence.protect(resident, equipmentSlot);
                // An empty slot created by the player in this menu stays empty for
                // spellbook users; MCA must not immediately refill it with iron gear.
                if (hasSpellbook && !previous.isEmpty() && stack.isEmpty())
                    ArmorPersistence.lockEmpty(resident, equipmentSlot);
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
            @Override public void setChanged() { super.setChanged(); }
            @Override public int getMaxStackSize() { return 1; }
            @Override public int getMaxStackSize(ItemStack stack) { return 1; }
        });
    }

    private void addResidentInventorySlot(int inventoryIndex, int x, int y) {
        addSlot(new Slot(new SimpleContainer(1), 0, x, y) {
            @Override public ItemStack getItem() {
                Container inventory = getResidentInventory();
                return inventory != null && inventoryIndex < inventory.getContainerSize()
                        ? inventory.getItem(inventoryIndex) : ItemStack.EMPTY;
            }
            @Override public boolean hasItem() { return !getItem().isEmpty(); }
            @Override public boolean mayPlace(ItemStack stack) {
                Container inventory = getResidentInventory();
                return inventory != null && inventoryIndex < inventory.getContainerSize()
                        && inventory.canPlaceItem(inventoryIndex, stack);
            }
            @Override public void set(ItemStack stack) {
                Container inventory = getResidentInventory();
                if (inventory == null || player.level().isClientSide
                        || inventoryIndex >= inventory.getContainerSize()) return;
                inventory.setItem(inventoryIndex, stack);
                inventory.setChanged();
                setChanged();
            }
            @Override public ItemStack remove(int amount) {
                Container inventory = getResidentInventory();
                if (inventory == null || inventoryIndex >= inventory.getContainerSize()) return ItemStack.EMPTY;
                ItemStack result = inventory.removeItem(inventoryIndex, amount);
                if (!result.isEmpty()) {
                    inventory.setChanged();
                    setChanged();
                }
                return result;
            }
            @Override public void setChanged() { super.setChanged(); }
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
        Slot source = slots.get(index);
        if (source == null || !source.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = source.getItem();
        ItemStack original = stack.copy();
        boolean moved = false;

        if (index == SPELLBOOK_SLOT) {
            moved = moveItemStackTo(stack, PLAYER_INVENTORY_START, slots.size(), true);
        } else if (index >= RESIDENT_INVENTORY_START && index < PLAYER_INVENTORY_START) {
            // MCA inventory -> resident equipment first, then player inventory.
            for (int i = EQUIPMENT_START; i < SPELLBOOK_SLOT && !stack.isEmpty(); i++) {
                Slot target = slots.get(i);
                if (!target.hasItem() && target.mayPlace(stack)) {
                    ItemStack one = stack.copy();
                    one.setCount(1);
                    target.set(one);
                    stack.shrink(1);
                    moved = true;
                    break;
                }
            }
            if (!stack.isEmpty()) moved |= moveItemStackTo(stack, PLAYER_INVENTORY_START, slots.size(), true);
        } else if (index >= PLAYER_INVENTORY_START) {
            // Player inventory -> equipment, spellbook, then MCA inventory.
            for (int i = EQUIPMENT_START; i < SPELLBOOK_SLOT && !stack.isEmpty(); i++) {
                Slot target = slots.get(i);
                if (!target.hasItem() && target.mayPlace(stack)) {
                    ItemStack one = stack.copy();
                    one.setCount(1);
                    target.set(one);
                    stack.shrink(1);
                    moved = true;
                    break;
                }
            }
            if (!stack.isEmpty() && slots.get(SPELLBOOK_SLOT).mayPlace(stack))
                moved |= moveItemStackTo(stack, SPELLBOOK_SLOT, SPELLBOOK_SLOT + 1, false);
            if (!stack.isEmpty()) moved |= moveItemStackTo(stack, RESIDENT_INVENTORY_START, PLAYER_INVENTORY_START, false);
        } else {
            moved = moveItemStackTo(stack, PLAYER_INVENTORY_START, slots.size(), true);
        }

        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) source.set(ItemStack.EMPTY); else source.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        source.onTake(player, stack);
        return original;
    }

    @Override public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) saveSlot();
    }
}
