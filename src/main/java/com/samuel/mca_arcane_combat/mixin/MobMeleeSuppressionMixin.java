package com.samuel.mca_arcane_combat.mixin;

import com.samuel.mca_arcane_combat.magic.InventorySpellGoal;
import com.samuel.mca_arcane_combat.magic.SpellcasterCapability;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Suppresses physical hits only while the resident's spell-combat goal is
 * actively controlling the encounter. When the goal yields, native melee works.
 */
@Mixin(Mob.class)
public abstract class MobMeleeSuppressionMixin {
    @Inject(method = "doHurtTarget", at = @At("HEAD"), cancellable = true)
    private void mcaArcane$cancelMeleeOnlyDuringSpellCombat(Entity target, CallbackInfoReturnable<Boolean> cir) {
        Mob attacker = (Mob) (Object) this;
        if (attacker.level().isClientSide || !SpellcasterCapability.isMcaResident(attacker)) return;
        if (!(target instanceof LivingEntity livingTarget) || !livingTarget.isAlive()) return;
        if (attacker.isAlliedTo(livingTarget)) return;

        boolean activelyCasting = attacker.goalSelector.getAvailableGoals().stream()
                .filter(wrapped -> wrapped.getGoal() instanceof InventorySpellGoal && wrapped.isRunning())
                .map(wrapped -> (InventorySpellGoal) wrapped.getGoal())
                .anyMatch(InventorySpellGoal::isActivelyCasting);
        if (activelyCasting) cir.setReturnValue(false);
    }
}
