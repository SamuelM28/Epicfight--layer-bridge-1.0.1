package com.samuel.mca_arcane_combat.magic;

import net.minecraft.world.Container;
import net.minecraft.world.entity.Mob;
import com.samuel.mca_arcane_combat.mixin.McaInventoryAccessor;

/**
 * Accesses MCA's actual resident inventory through a Mixin accessor.
 * Reflection by the Mojmap name "getInventory" is unsafe in Forge production,
 * where vanilla members are remapped to SRG names.
 */
public final class McaInventoryAccess {
    private McaInventoryAccess() {}

    public static Container getInventory(Mob mob) {
        if (mob instanceof McaInventoryAccessor accessor) {
            return accessor.mcaArcane$getInventory();
        }
        return null;
    }
}
