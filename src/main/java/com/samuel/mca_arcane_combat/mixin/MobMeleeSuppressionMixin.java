package com.samuel.mca_arcane_combat.mixin;

import com.samuel.mca_arcane_combat.magic.InventoryMagicScanner;
import com.samuel.mca_arcane_combat.magic.SpellcasterCapability;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Enforces spell-only combat for MCA residents carrying a loaded spellbook or staff. */
@Mixin(Mob.class)
public abstract class MobMeleeSuppressionMixin {
    @Inject(method = "doHurtTarget", at = @At("HEAD"), cancellable = true)
    private void mcaArcane$cancelMeleeWhenMagicLoadoutExists(Entity target, CallbackInfoReturnable<Boolean> cir) {
        Mob attacker = (Mob) (Object) this;
        if (attacker.level().isClientSide || !SpellcasterCapability.isMcaResident(attacker)) return;
        if (!(target instanceof LivingEntity livingTarget) || !livingTarget.isAlive()) return;
        if (attacker.isAlliedTo(livingTarget)) return;
        if (InventoryMagicScanner.scan(attacker).hasMagicLoadout()) cir.setReturnValue(false);
    }
}
