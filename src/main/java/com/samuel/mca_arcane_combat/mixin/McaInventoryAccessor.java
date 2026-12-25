package com.samuel.mca_arcane_combat.mixin;

import net.minecraft.world.SimpleContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Access to MCA 7.7.x's private resident inventory field. */
@Pseudo
@Mixin(targets = "forge.net.conczin.mca.entity.VillagerEntityMCA", remap = false)
public interface McaInventoryAccessor {
    @Accessor(value = "inventory", remap = false)
    SimpleContainer mcaArcane$getInventory();
}
