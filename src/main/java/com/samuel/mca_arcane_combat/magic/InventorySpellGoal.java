package com.samuel.mca_arcane_combat.magic;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.ai.goal.Goal;
import java.util.EnumSet;

/** Makes a resident with a valid spellbook/staff fight through spells only. */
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

    @Override public boolean canUse() {
        if (!mob.isAlive() || mob.isNoAi() || mob.level().isClientSide
                || !mob.getCapability(SpellcasterCapability.DATA).isPresent()) return false;
        refreshInventoryIfNeeded();
        target = McaTargetResolver.target(mob);
        return hasMagicLoadout() && validTarget(target);
    }

    @Override public boolean canContinueToUse() {
        if (!mob.isAlive() || mob.isRemoved() || mob.isNoAi()) return false;
        refreshInventoryIfNeeded();
        target = McaTargetResolver.target(mob);
        return hasMagicLoadout() && validTarget(target);
    }

    @Override public void start() {
        if (target != null) mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        selectAndStart();
    }

    @Override public void tick() {
        target = McaTargetResolver.target(mob);
        if (!validTarget(target)) {
            if (session != null) session.cancel();
            session = null;
            return;
        }
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (session != null && session.isActive()) {
            if (session.tick()) return; // Never interrupt an active/channelled cast.
            session = null;
        }
        refreshInventoryIfNeeded();
        if (!hasMagicLoadout()) return;
        selectAndStart();
        if (session == null) maintainCastingPosition();
    }

    @Override public void stop() {
        if (session != null) session.cancel();
        session = null;
        choice = null;
        target = null;
    }

    private void selectAndStart() {
        if (session != null && session.isActive()) return;
        final SpellSelector.Choice[] selected = new SpellSelector.Choice[1];
        mob.getCapability(SpellcasterCapability.DATA).ifPresent(data ->
                selected[0] = SpellSelector.choose(mob, target, snapshot, data.magic()));
        choice = selected[0];
        if (choice == null) return;
        mob.getCapability(SpellcasterCapability.DATA).ifPresent(data -> {
            SpellCastSession next = new SpellCastSession(mob, choice, data.magic());
            if (next.start() && next.isActive()) session = next;
        });
        choice = null;
    }

    private boolean validTarget(LivingEntity candidate) {
        return candidate != null && candidate.isAlive() && candidate != mob && !mob.isAlliedTo(candidate);
    }
    private void refreshInventoryIfNeeded() {
        if (snapshot == null || mob.tickCount - lastScanTick >= 5) {
            snapshot = InventoryMagicScanner.scan(mob);
            lastScanTick = mob.tickCount;
        }
    }
    private boolean hasMagicLoadout() {
        return snapshot != null && snapshot.hasMagicLoadout();
    }
    private void maintainCastingPosition() {
        if (target == null || mob.getNavigation() == null) return;
        double distance = mob.distanceTo(target);
        if (distance > SpellPriorityConfig.MAX_CAST_RANGE.get() || !mob.hasLineOfSight(target)) {
            mob.getNavigation().moveTo(target, 1.0);
        } else if (distance < 2.0) {
            Vec3 away = mob.position().subtract(target.position());
            if (away.lengthSqr() < 0.001) away = new Vec3(1, 0, 0);
            Vec3 destination = mob.position().add(away.normalize().scale(2.5));
            mob.getNavigation().moveTo(destination.x, destination.y, destination.z, 1.0);
        }
    }
}
