package com.samuel.mca_arcane_combat.mixin;

import com.samuel.mca_arcane_combat.magic.DuelManager;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {
        "forge.net.conczin.mca.entity.interaction.VillagerCommandHandler",
        "net.conczin.mca.entity.interaction.VillagerCommandHandler",
        "net.mca.entity.interaction.VillagerCommandHandler"
}, remap = false)
public abstract class McaDuelCommandMixin {
    @Inject(method = "handle", at = @At("HEAD"), cancellable = true, remap = false)
    private void mcaArcane$startDuel(ServerPlayer player, String command, CallbackInfoReturnable<Boolean> cir) {
        if (!"duel".equals(command)) return;
        DuelManager.startFromCommandHandler(this, player);
        cir.setReturnValue(true);
    }
}
