package com.samuel.mca_arcane_combat.magic;

import com.samuel.mca_arcane_combat.McaArcaneCombat;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = McaArcaneCombat.MOD_ID)
public final class McaGuardIntegration {
    private McaGuardIntegration() {}

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof Mob mob)) return;
        if (!SpellcasterCapability.isMcaResident(mob) || !McaTargetResolver.isGuard(mob)) return;
        boolean alreadyInstalled = mob.goalSelector.getAvailableGoals().stream()
                .anyMatch(wrapped -> wrapped.getGoal() instanceof InventorySpellGoal);
        if (!alreadyInstalled) {
            // Higher priority than MCA's melee goal only while a usable spell is available.
            mob.goalSelector.addGoal(0, new InventorySpellGoal(mob));
            McaArcaneCombat.LOGGER.info("Installed inventory-driven spell combat on MCA guard {}", mob.getUUID());
        }
    }
}
