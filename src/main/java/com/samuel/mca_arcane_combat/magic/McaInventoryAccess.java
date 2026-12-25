package com.samuel.mca_arcane_combat.magic;

import net.minecraft.world.Container;
import net.minecraft.world.entity.Mob;
import java.lang.reflect.Method;

/** MCA resident inventory adapter; reflection isolates MCA's Forge package layout. */
public final class McaInventoryAccess {
    private McaInventoryAccess() {}
    public static Container getInventory(Mob mob) {
        if (mob == null) return null;
        try {
            Method method = mob.getClass().getMethod("getInventory");
            Object value = method.invoke(mob);
            return value instanceof Container container ? container : null;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }
}
