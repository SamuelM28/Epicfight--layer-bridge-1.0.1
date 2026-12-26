package com.samuel.mca_arcane_combat.mixin;

import com.samuel.mca_arcane_combat.magic.ArmorPersistence;
import com.samuel.mca_arcane_combat.magic.SpellcasterCapability;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stops MCA/other resident equipment routines from replacing armor explicitly
 * supplied by the player. Death cleanup is intentionally allowed to run.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityArmorPersistenceMixin {
    @Inject(method = "setItemSlot", at = @At("HEAD"), cancellable = true)
    private void mcaArcane$keepPlayerArmor(EquipmentSlot slot, ItemStack stack, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.level().isClientSide || entity.isDeadOrDying()) return;
        if (!SpellcasterCapability.isMcaResident(entity)) return;
        if (ArmorPersistence.isProtected(entity, slot)) ci.cancel();
    }
}
