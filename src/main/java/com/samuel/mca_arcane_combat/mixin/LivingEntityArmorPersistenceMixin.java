package com.samuel.mca_arcane_combat.mixin;

import com.samuel.mca_arcane_combat.magic.ArmorPersistence;
import com.samuel.mca_arcane_combat.magic.SpellcasterCapability;
import com.samuel.mca_arcane_combat.magic.InventoryMagicScanner;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stops MCA/other resident equipment routines from replacing armor explicitly
 * supplied by the player. Mob owns the concrete setItemSlot implementation;
 * LivingEntity only declares it abstract, so injecting there crashes Mixin.
 * Death cleanup is intentionally allowed to run.
 */
@Mixin(Mob.class)
public abstract class LivingEntityArmorPersistenceMixin {
    @Inject(
            method = "setItemSlot(Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void mcaArcane$keepPlayerArmor(EquipmentSlot slot, ItemStack stack, CallbackInfo ci) {
        Mob entity = (Mob) (Object) this;
        if (entity.level().isClientSide || entity.isDeadOrDying()) return;
        if (!SpellcasterCapability.isMcaResident(entity)) return;
        if (ArmorPersistence.isProtected(entity, slot)) {
            ci.cancel();
            return;
        }
        // Respect a deliberately emptied equipment slot only while the resident
        // still owns a usable spellbook. Re-equipping through the menu unlocks it.
        if (ArmorPersistence.isEmptyLocked(entity, slot)
                && InventoryMagicScanner.scan(entity).hasUsableBook()
                && !stack.isEmpty()) ci.cancel();
    }
}
