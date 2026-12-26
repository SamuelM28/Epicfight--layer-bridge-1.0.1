package com.samuel.mca_arcane_combat.magic;

import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Reads spell containers from the dedicated arcane slot, MCA inventory and equipment. */
public final class InventoryMagicScanner {
    private InventoryMagicScanner() {}
    public record SpellEntry(AbstractSpell spell, int level, int inventorySlot, ItemStack sourceStack, MagicItemKind sourceKind) {}
    public record FoundItem(int slot, ItemStack stack, MagicItemKind kind, List<SpellEntry> spells) {}
    public record Snapshot(List<FoundItem> items, List<SpellEntry> spells, FoundItem staff, FoundItem spellbook) {
        public boolean hasUsableBook() { return spellbook != null && !spellbook.spells().isEmpty(); }
        /** A staff is a physical weapon; a separate spellbook may provide its spells. */
        public boolean hasMagicLoadout() {
            boolean hasFocus = staff != null || spellbook != null
                    || items.stream().anyMatch(item -> item.kind() == MagicItemKind.IMBUED_ITEM
                    || item.kind() == MagicItemKind.CASTING_IMPLEMENT);
            return hasFocus && spells.stream().anyMatch(InventoryMagicScanner::isUsable);
        }
        public boolean hasCombatSpell() { return spells.stream().anyMatch(InventoryMagicScanner::isOffensive); }
        public boolean hasSupportSpell() { return spells.stream().anyMatch(entry ->
                entry.spell() != null && SpellCategoryUtil.classify(entry.spell()) == SpellCategory.SUPPORT
                        && isUsable(entry)); }
    }

    private static boolean isUsable(SpellEntry entry) {
        AbstractSpell spell = entry.spell();
        return spell != null && spell != SpellRegistry.none() && spell.isEnabled()
                && spell.getCastType() != CastType.NONE;
    }
    private static boolean isOffensive(SpellEntry entry) {
        if (!isUsable(entry)) return false;
        SpellCategory category = SpellCategoryUtil.classify(entry.spell());
        return category != SpellCategory.SUPPORT && category != SpellCategory.UTILITY;
    }

    /**
     * MCA stores held weapons in its own inventory. Move a recognized Iron's staff
     * into MAINHAND and preserve the previous weapon in the staff's old slot.
     */
    public static void equipInventoryStaff(Mob mob) {
        if (mob == null || mob.level().isClientSide) return;
        Container inventory = McaInventoryAccess.getInventory(mob);
        if (inventory == null) return;
        ItemStack held = mob.getItemBySlot(EquipmentSlot.MAINHAND);
        if (isStaffStack(held)) return;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack candidate = inventory.getItem(slot);
            if (candidate.isEmpty() || !isStaffStack(candidate)) continue;
            ItemStack staff = candidate.copy();
            staff.setCount(1);
            ItemStack previous = held.copy();
            mob.setItemSlot(EquipmentSlot.MAINHAND, staff);
            inventory.setItem(slot, previous);
            // MCA drops its internal inventory separately on death. The staff is now
            // equipment, so guarantee its equipment drop instead of silently deleting it.
            mob.setDropChance(EquipmentSlot.MAINHAND, 1.0F);
            return;
        }
    }

    public static Snapshot scan(Mob mob) {
        List<FoundItem> found = new ArrayList<>();
        List<SpellEntry> spells = new ArrayList<>();
        FoundItem staff = null, book = null;
        SpellcasterData spellcaster = mob.getCapability(SpellcasterCapability.DATA).orElse(null);
        if (spellcaster != null && !spellcaster.getSpellbook().isEmpty()) {
            FoundItem item = inspect(-2, spellcaster.getSpellbook());
            if (item != null && item.kind() == MagicItemKind.SPELLBOOK) {
                found.add(item);
                if (book == null && !item.spells().isEmpty()) book = item;
                spells.addAll(item.spells());
            }
        }
        Container inventory = McaInventoryAccess.getInventory(mob);
        if (inventory != null) {
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (stack.isEmpty()) continue;
                FoundItem item = inspect(slot, stack);
                if (item == null) continue;
                found.add(item);
                if (item.kind() == MagicItemKind.STAFF && staff == null) staff = item;
                if (item.kind() == MagicItemKind.SPELLBOOK && book == null && !item.spells().isEmpty()) book = item;
                if (item.kind() == MagicItemKind.SPELLBOOK || item.kind() == MagicItemKind.STAFF || item.kind() == MagicItemKind.IMBUED_ITEM) spells.addAll(item.spells());
            }
        }
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
            ItemStack stack = mob.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            FoundItem item = inspect(-1, stack);
            if (item == null) continue;
            if (item.kind() == MagicItemKind.STAFF && staff == null) staff = item;
            if (item.kind() == MagicItemKind.SPELLBOOK && book == null && !item.spells().isEmpty()) book = item;
            if (item.kind() == MagicItemKind.SPELLBOOK || item.kind() == MagicItemKind.STAFF || item.kind() == MagicItemKind.IMBUED_ITEM) spells.addAll(item.spells());
            found.add(item);
        }
        return new Snapshot(List.copyOf(found), List.copyOf(spells), staff, book);
    }

    private static FoundItem inspect(int slot, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        String id = String.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem())).toLowerCase(Locale.ROOT);
        String hierarchy = hierarchy(stack.getItem().getClass());
        boolean isBook = hierarchy.contains("spellbook") || id.contains("spellbook") || id.contains("spell_book");
        boolean isStaff = hierarchy.contains("staff") || id.contains("staff");
        boolean hasSpellData = ISpellContainer.isSpellContainer(stack);
        if (!isBook && !isStaff && !hasSpellData && !hierarchy.contains("castingitem")) return null;
        MagicItemKind kind = isBook ? MagicItemKind.SPELLBOOK : isStaff ? MagicItemKind.STAFF
                : hasSpellData ? MagicItemKind.IMBUED_ITEM : MagicItemKind.CASTING_IMPLEMENT;
        List<SpellEntry> entries = new ArrayList<>();
        if (hasSpellData) {
            try {
                for (Object spellSlot : ISpellContainer.get(stack).getActiveSpells()) {
                    AbstractSpell spell = readSpell(spellSlot);
                    int level = readLevel(spellSlot);
                    if (spell != null) entries.add(new SpellEntry(spell, Math.max(1, level), slot, stack.copy(), kind));
                }
            } catch (RuntimeException | LinkageError ignored) { }
        }
        return new FoundItem(slot, stack.copy(), kind, List.copyOf(entries));
    }

    public static boolean isStaffStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        String id = String.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem())).toLowerCase(Locale.ROOT);
        return id.contains("staff") || hierarchy(stack.getItem().getClass()).contains("staff");
    }

    private static AbstractSpell readSpell(Object slot) {
        if (slot == null) return null;
        for (String name : new String[]{"getSpell", "spell", "getSkill", "skill", "skillData"}) {
            try {
                Object value = slot.getClass().getMethod(name).invoke(slot);
                if (value instanceof AbstractSpell spell) return spell;
                if (value != null && value != slot) {
                    for (String nested : new String[]{"getSpell", "spell", "getSkill", "skill"}) {
                        try {
                            Object nestedValue = value.getClass().getMethod(nested).invoke(value);
                            if (nestedValue instanceof AbstractSpell spell) return spell;
                        } catch (ReflectiveOperationException ignored) {}
                    }
                }
            } catch (ReflectiveOperationException ignored) {}
        }
        return null;
    }
    private static int readLevel(Object slot) {
        if (slot == null) return 1;
        for (String name : new String[]{"getLevel", "level", "getSpellLevel"}) {
            try {
                Object value = slot.getClass().getMethod(name).invoke(slot);
                if (value instanceof Number number) return number.intValue();
            } catch (ReflectiveOperationException ignored) {}
        }
        return 1;
    }
    private static String hierarchy(Class<?> type) {
        StringBuilder result = new StringBuilder();
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            result.append(current.getSimpleName().toLowerCase(Locale.ROOT)).append(' ');
            for (Class<?> iface : current.getInterfaces()) result.append(iface.getSimpleName().toLowerCase(Locale.ROOT)).append(' ');
        }
        return result.toString();
    }
}