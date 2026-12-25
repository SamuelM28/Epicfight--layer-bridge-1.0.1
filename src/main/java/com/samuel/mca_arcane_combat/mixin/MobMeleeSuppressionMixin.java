package com.samuel.mca_arcane_combat.mixin;

import com.samuel.mca_arcane_combat.magic.InventoryMagicScanner;
import com.samuel.mca_arcane_combat.magic.McaTargetResolver;
import com.samuel.mca_arcane_combat.magic.SpellcasterCapability;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Final guard against MCA/Heartstead Brain melee tasks: if the resident has a combat spell
 * in an inventory focus, a sword hit is cancelled even if another AI goal tries to swing.
 */
@Mixin(Mob.class)
public abstract class MobMeleeSuppressionMixin {
    @Inject(method = "doHurtTarget", at = @At("HEAD"), cancellable = true)
    private void mcaArcane$cancelMeleeWhenSpellFocusExists(Entity target, CallbackInfoReturnable<Boolean> cir) {
        Mob attacker = (Mob) (Object) this;
        if (attacker.level().isClientSide || !SpellcasterCapability.isMcaResident(attacker)) return;
        if (!(target instanceof LivingEntity livingTarget) || !livingTarget.isAlive()) return;
        if (attacker.isAlliedTo(livingTarget)) return;
        // Do not block a spell implementation that applies its final hit through doHurtTarget.
        if (attacker.getCapability(SpellcasterCapability.DATA).map(data -> data.magic().isCasting()).orElse(false)) return;

        LivingEntity currentTarget = McaTargetResolver.target(attacker);
        if (currentTarget != livingTarget) return;

        if (InventoryMagicScanner.scan(attacker).hasCombatSpell()) {
            cir.setReturnValue(false);
        }
    }
}
