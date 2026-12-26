package com.samuel.mca_arcane_combat.mixin;

import com.samuel.mca_arcane_combat.magic.DuelManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {
        "forge.net.conczin.mca.entity.VillagerEntityMCA",
        "net.conczin.mca.entity.VillagerEntityMCA",
        "net.mca.entity.VillagerEntityMCA"
}, remap = false)
public abstract class McaDuelFriendMixin {
    @Inject(method = "isFriend", at = @At("HEAD"), cancellable = true, remap = false)
    private void mcaArcane$treatPlayerAsFriendDuringDuel(EntityType<?> type, CallbackInfoReturnable<Boolean> cir) {
        if (type == EntityType.PLAYER && DuelManager.isDuelingResident((Entity) (Object) this)) {
            // During a duel the paired player is a temporary opponent, not an MCA friend.
            cir.setReturnValue(false);
        }
    }
}
