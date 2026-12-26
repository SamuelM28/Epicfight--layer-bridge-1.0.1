package com.samuel.mca_arcane_combat.magic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Tracks armor pieces explicitly equipped by a player. Only slot ownership is
 * persisted; the ItemStack itself remains in the entity equipment slot, so no
 * second copy of the armor is created.
 */
public final class ArmorPersistence {
    private static final String ROOT = "McaArcaneCombat";
    private static final String PREFIX = "PlayerArmor_";

    private ArmorPersistence() {}

    public static boolean isArmorSlot(EquipmentSlot slot) {
        return slot == EquipmentSlot.HEAD || slot == EquipmentSlot.CHEST
                || slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET;
    }

    public static boolean isProtected(Entity entity, EquipmentSlot slot) {
        if (entity == null || !isArmorSlot(slot)) return false;
        return entity.getPersistentData().getCompound(ROOT).getBoolean(PREFIX + slot.getName());
    }

    public static void protect(Entity entity, EquipmentSlot slot) {
        if (entity == null || !isArmorSlot(slot)) return;
        CompoundTag persistent = entity.getPersistentData();
        CompoundTag root = persistent.getCompound(ROOT);
        root.putBoolean(PREFIX + slot.getName(), true);
        persistent.put(ROOT, root);
    }

    public static void release(Entity entity, EquipmentSlot slot) {
        if (entity == null || !isArmorSlot(slot)) return;
        CompoundTag persistent = entity.getPersistentData();
        CompoundTag root = persistent.getCompound(ROOT);
        root.remove(PREFIX + slot.getName());
        if (root.isEmpty()) persistent.remove(ROOT);
        else persistent.put(ROOT, root);
    }
}
