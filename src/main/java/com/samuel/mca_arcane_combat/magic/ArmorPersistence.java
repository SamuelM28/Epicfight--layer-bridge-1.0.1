package com.samuel.mca_arcane_combat.magic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Persists equipment ownership and player-requested empty slots for MCA residents.
 * Empty-slot locks are only enforced while the resident still has a usable spellbook.
 */
public final class ArmorPersistence {
    private static final String ROOT = "McaArcaneCombat";
    private static final String PREFIX = "PlayerArmor_";
    private static final String EMPTY_PREFIX = "PlayerEmpty_";

    private ArmorPersistence() {}

    public static boolean isArmorSlot(EquipmentSlot slot) {
        return slot == EquipmentSlot.HEAD || slot == EquipmentSlot.CHEST
                || slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET;
    }

    public static boolean isEquipmentSlot(EquipmentSlot slot) {
        return isArmorSlot(slot) || slot == EquipmentSlot.MAINHAND;
    }

    public static boolean isProtected(Entity entity, EquipmentSlot slot) {
        if (entity == null || !isArmorSlot(slot)) return false;
        return entity.getPersistentData().getCompound(ROOT).getBoolean(PREFIX + slot.getName());
    }

    public static boolean isEmptyLocked(Entity entity, EquipmentSlot slot) {
        if (entity == null || !isEquipmentSlot(slot)) return false;
        return entity.getPersistentData().getCompound(ROOT).getBoolean(EMPTY_PREFIX + slot.getName());
    }

    public static void protect(Entity entity, EquipmentSlot slot) {
        if (entity == null || !isArmorSlot(slot)) return;
        CompoundTag persistent = entity.getPersistentData();
        CompoundTag root = persistent.getCompound(ROOT);
        root.putBoolean(PREFIX + slot.getName(), true);
        persistent.put(ROOT, root);
    }

    public static void lockEmpty(Entity entity, EquipmentSlot slot) {
        if (entity == null || !isEquipmentSlot(slot)) return;
        CompoundTag persistent = entity.getPersistentData();
        CompoundTag root = persistent.getCompound(ROOT);
        root.putBoolean(EMPTY_PREFIX + slot.getName(), true);
        persistent.put(ROOT, root);
    }

    public static void release(Entity entity, EquipmentSlot slot) {
        if (entity == null || !isArmorSlot(slot)) return;
        CompoundTag persistent = entity.getPersistentData();
        CompoundTag root = persistent.getCompound(ROOT);
        root.remove(PREFIX + slot.getName());
        cleanRoot(persistent, root);
    }

    public static void unlockEmpty(Entity entity, EquipmentSlot slot) {
        if (entity == null || !isEquipmentSlot(slot)) return;
        CompoundTag persistent = entity.getPersistentData();
        CompoundTag root = persistent.getCompound(ROOT);
        root.remove(EMPTY_PREFIX + slot.getName());
        cleanRoot(persistent, root);
    }

    private static void cleanRoot(CompoundTag persistent, CompoundTag root) {
        if (root.isEmpty()) persistent.remove(ROOT);
        else persistent.put(ROOT, root);
    }
}
