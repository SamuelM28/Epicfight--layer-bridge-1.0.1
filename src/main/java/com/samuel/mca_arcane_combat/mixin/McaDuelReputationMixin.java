package com.samuel.mca_arcane_combat.mixin;

import com.samuel.mca_arcane_combat.magic.DuelManager;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * MCA reduces resident/player relationship hearts inside VillagerEntityMCA.hurt
 * before the normal Forge hurt event. Skip only that relationship penalty for
 * the resident currently participating in our friendly duel.
 */
@Pseudo
@Mixin(targets = "forge.net.conczin.mca.entity.VillagerEntityMCA", remap = false)
public abstract class McaDuelReputationMixin {
    @Redirect(
            method = "m_6469_",
            at = @At(
                    value = "INVOKE",
                    target = "Lforge/net/conczin/mca/entity/ai/Memories;modHearts(I)V"
            ),
            remap = false
    )
    private void mcaArcane$preserveRelationshipHearts(@Coerce Object memories, int amount) {
        if (DuelManager.isDuelingResident((Entity) (Object) this)) {
            return;
        }
        try {
            memories.getClass().getMethod("modHearts", int.class).invoke(memories, amount);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to update MCA relationship hearts", exception);
        }
    }
}
