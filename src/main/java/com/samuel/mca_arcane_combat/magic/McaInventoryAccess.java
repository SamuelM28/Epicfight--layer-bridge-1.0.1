package com.samuel.mca_arcane_combat.magic;

import net.minecraft.world.Container;
import net.minecraft.world.entity.Mob;

import java.lang.reflect.Method;

/**
 * Reads the public inventory accessor exposed by MCA residents.
 * MCA stores its inventory in an UpdatableInventory implementation; its
 * concrete field type differs between loader builds, so do not bind a Mixin
 * accessor to a guessed field descriptor.
 */
public final class McaInventoryAccess {
    private McaInventoryAccess() {}

    public static Container getInventory(Mob mob) {
        if (mob == null) return null;
        for (Class<?> type = mob.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Method method = type.getMethod("getInventory");
                Object inventory = method.invoke(mob);
                if (inventory instanceof Container container) return container;
            } catch (ReflectiveOperationException | SecurityException ignored) {
                // Try the next class in the hierarchy.
            }
        }
        return null;
    }
}
