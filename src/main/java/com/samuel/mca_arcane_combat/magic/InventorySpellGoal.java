package com.samuel.mca_arcane_combat.magic;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import java.util.EnumSet;

/**
 * Spell-first combat goal. It only runs when a real spell in the resident's inventory
 * passes Iron's pre-cast checks; otherwise MCA/Heartstead's normal sword AI remains available.
 */
public final class InventorySpellGoal extends Goal {
    private final Mob mob;
    private InventoryMagicScanner.Snapshot snapshot;
    private SpellSelector.Choice choice;
    private SpellCastSession session;
    private LivingEntity target;
    private int lastScanTick = Integer.MIN_VALUE;

    public InventorySpellGoal(Mob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!mob.isAlive() || mob.isNoAi() || mob.level().isClientSide) return false;
        if (mob.getCapability(SpellcasterCapability.DATA).isEmpty()) return false;
        target = McaTargetResolver.target(mob);
        if (target == null || !target.isAlive() || mob.isAlliedTo(target) || !mob.hasLineOfSight(target)) return false;
        if (mob.tickCount - lastScanTick >= 5 || snapshot == null) {
            snapshot = InventoryMagicScanner.scan(mob);
            lastScanTick = mob.tickCount;
        }
        if (snapshot.spells().isEmpty()) return false;
        final SpellSelector.Choice[] selected = new SpellSelector.Choice[1];
        mob.getCapability(SpellcasterCapability.DATA).ifPresent(data ->
                selected[0] = SpellSelector.choose(mob, target, snapshot, data.magic()));
        choice = selected[0];
        return choice != null;
    }

    @Override
    public boolean canContinueToUse() {
        return session != null && session.isActive() && target != null && target.isAlive()
                && !mob.isRemoved() && !mob.isNoAi();
    }

    @Override
    public void start() {
        if (choice == null) return;
        equipStaffIfAvailable();
        mob.getLookControl().setLookAt(choice.target(), 30.0F, 30.0F);
        mob.getCapability(SpellcasterCapability.DATA).ifPresent(data -> {
            session = new SpellCastSession(mob, choice, data.magic());
            if (!session.start()) session = null;
        });
    }

    @Override
    public void tick() {
        if (session == null) return;
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (!session.tick()) session = null;
    }

    @Override
    public void stop() {
        if (session != null) session.cancel();
        session = null;
        choice = null;
    }

    private void equipStaffIfAvailable() {
        if (snapshot == null || snapshot.staff() == null || snapshot.staff().slot() < 0) return;
        Container inventory = McaInventoryAccess.getInventory(mob);
        if (inventory == null) return;
        int slot = snapshot.staff().slot();
        ItemStack staff = inventory.getItem(slot);
        if (staff.isEmpty() || staff == mob.getMainHandItem()) return;
        ItemStack oldMain = mob.getMainHandItem().copy();
        inventory.setItem(slot, oldMain);
        mob.setItemSlot(EquipmentSlot.MAINHAND, staff.copy());
    }
}
