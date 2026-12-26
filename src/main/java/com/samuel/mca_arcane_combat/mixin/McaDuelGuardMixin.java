package com.samuel.mca_arcane_combat.mixin;

import com.samuel.mca_arcane_combat.magic.DuelManager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents MCA's guard sensor from classifying a player in a friendly duel
 * as a guard enemy. This does not read or modify village reputation.
 */
@Pseudo
@Mixin(targets = {
        "forge.net.conczin.mca.entity.ai.brain.sensor.GuardEnemiesSensor",
        "net.conczin.mca.entity.ai.brain.sensor.GuardEnemiesSensor",
        "net.mca.entity.ai.brain.sensor.GuardEnemiesSensor"
}, remap = false)
public abstract class McaDuelGuardMixin {
    @Inject(method = "isGuardEnemy", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mcaArcane$ignoreDuelingPlayer(
            LivingEntity candidate, LivingEntity observer,
            CallbackInfoReturnable<Boolean> cir) {
        if (candidate instanceof Player && DuelManager.isDuelingPlayer(candidate)) {
            // Let only the selected resident recognize its paired player as an enemy.
            // Every other guard still ignores the player, so the duel stays isolated.
            cir.setReturnValue(DuelManager.isDuelOpponent(observer, candidate));
        }
    }
}
