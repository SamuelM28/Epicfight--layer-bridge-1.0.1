package com.samuel.mca_arcane_combat.magic;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.ai.goal.Goal;
import java.util.EnumSet;

/** Makes a resident with a valid spellbook/staff fight through spells only. */
public final class InventorySpellGoal extends Goal {
    private static final int THREAT_MEMORY_TICKS = 100;
    private final Mob mob;
    private InventoryMagicScanner.Snapshot snapshot;
    private SpellSelector.Choice choice;
    private SpellCastSession session;
    private LivingEntity target;
    private int lastTargetSeenTick = Integer.MIN_VALUE;
    private int lastScanTick = Integer.MIN_VALUE;

    public InventorySpellGoal(Mob mob) {
        this.mob = mob;
        // Top priority with MOVE/LOOK: the resident's native melee goals cannot
        // take control while this spell-only goal has a valid magical loadout.
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override public boolean canUse() {
        if (!mob.isAlive() || mob.isNoAi() || mob.level().isClientSide
                || !mob.getCapability(SpellcasterCapability.DATA).isPresent()) return false;
        refreshInventoryIfNeeded();
        if (!hasMagicLoadout()) return false;
        captureAndSuppressPhysicalTarget();
        return validTarget(target) || hasRecentThreatAndSupport();
    }

    @Override public boolean canContinueToUse() {
        if (!mob.isAlive() || mob.isRemoved() || mob.isNoAi()) return false;
        refreshInventoryIfNeeded();
        if (!hasMagicLoadout()) return false;
        captureAndSuppressPhysicalTarget();
        return validTarget(target) || hasRecentThreatAndSupport()
                || (session != null && session.isActive());
    }

    @Override public void start() {
        if (validTarget(target)) mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        selectAndStart();
    }

    @Override public void tick() {
        refreshInventoryIfNeeded();
        if (!hasMagicLoadout()) return;
        captureAndSuppressPhysicalTarget();
        boolean enemyAvailable = validTarget(target);
        if (enemyAvailable) mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        else if (!hasRecentThreatAndSupport()) {
            if (session != null) session.cancel();
            session = null;
            return;
        }

        // Keep the current cast intact while its channel lifecycle is active.
        if (session != null && session.isActive()) {
            if (session.tick()) return;
            session = null;
        }
        if (!hasMagicLoadout()) return;
        selectAndStart();
        if (session == null && enemyAvailable) maintainCastingPosition();
    }

    @Override public void stop() {
        if (session != null) session.cancel();
        session = null;
        choice = null;
        // If the resident's book/staff was removed, hand its last valid threat
        // back to MCA so its ordinary guard behaviour can resume normally.
        if (!hasMagicLoadout() && validTarget(target)) {
            McaTargetResolver.restorePhysicalCombatTarget(mob, target);
        }
        target = null;
        lastTargetSeenTick = Integer.MIN_VALUE;
    }

    /**
     * Preserve MCA's hostile target locally for spell selection, then erase the
     * Brain/Mob melee target so MCA's physical attack behaviours stop running.
     * Social, schedule, inventory and non-combat Brain memories are untouched.
     */
    private void captureAndSuppressPhysicalTarget() {
        LivingEntity acquired = McaTargetResolver.target(mob);
        if (validTarget(acquired)) {
            target = acquired;
            lastTargetSeenTick = mob.tickCount;
        } else if (!validTarget(target)
                || mob.tickCount - lastTargetSeenTick > THREAT_MEMORY_TICKS) {
            target = null;
        }
        McaTargetResolver.clearPhysicalCombatTarget(mob);
    }

    private void selectAndStart() {
        if (session != null && session.isActive()) return;
        final SpellSelector.Choice[] selected = new SpellSelector.Choice[1];
        mob.getCapability(SpellcasterCapability.DATA).ifPresent(data ->
                selected[0] = SpellSelector.choose(mob, validTarget(target) ? target : null, snapshot, data.magic()));
        choice = selected[0];
        if (choice == null) return;
        mob.getCapability(SpellcasterCapability.DATA).ifPresent(data -> {
            SpellCastSession next = new SpellCastSession(mob, choice, data.magic());
            if (next.start() && next.isActive()) session = next;
        });
        choice = null;
    }

    private boolean hasRecentThreatAndSupport() {
        if (snapshot == null || !snapshot.hasSupportSpell()) return false;
        LivingEntity attacker = mob.getLastHurtByMob();
        return attacker != null && attacker.isAlive() && attacker != mob && !mob.isAlliedTo(attacker)
                && mob.tickCount - mob.getLastHurtByMobTimestamp() <= THREAT_MEMORY_TICKS;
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
