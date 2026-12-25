package com.samuel.mca_arcane_combat.magic;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Inventory-level detector kept independent from MCA and Heartstead AI classes.
 * The final entity adapter will pass the NPC's ordinary inventory/container here.
 */
public final class InventoryMagicScanner {
    private InventoryMagicScanner() {}

    public record FoundMagicItem(int slot, ItemStack stack, MagicItemKind kind) {}

    public static List<FoundMagicItem> scan(Container inventory) {
        List<FoundMagicItem> found = new ArrayList<>();
        if (inventory == null) return found;

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            MagicItemKind kind = classify(stack);
            if (kind != null) found.add(new FoundMagicItem(slot, stack.copy(), kind));
        }
        return found;
    }

    /** Uses registry id and class hierarchy names to avoid hard-linking to unstable item internals. */
    public static MagicItemKind classify(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String registryId = id == null ? "" : id.toString().toLowerCase(Locale.ROOT);
        String classNames = classHierarchy(stack.getItem().getClass());

        if (classNames.contains("spellbook") || registryId.contains("spell_book") || registryId.contains("spellbook")) {
            return MagicItemKind.SPELLBOOK;
        }
        if (classNames.contains("staffitem") || classNames.contains("staff_item") || registryId.contains("staff")) {
            return MagicItemKind.STAFF;
        }
        if (classNames.contains("castingitem") || classNames.contains("casting_item")) {
            return MagicItemKind.OTHER_CASTING_ITEM;
        }
        return null;
    }

    private static String classHierarchy(Class<?> type) {
        StringBuilder names = new StringBuilder();
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            names.append(current.getSimpleName().toLowerCase(Locale.ROOT)).append(' ');
        }
        return names.toString();
    }
}
