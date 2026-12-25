package com.samuel.mca_arcane_combat.magic;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import java.lang.reflect.Method;
import java.util.Optional;

/** Reads and, only for spell-equipped residents, clears MCA's physical combat target. */
public final class McaTargetResolver {
    private McaTargetResolver() {}

    public static LivingEntity target(Mob mob) {
        LivingEntity brainTarget = readBrainTarget(mob, "getBrain");
        if (brainTarget != null) return brainTarget;
        brainTarget = readBrainTarget(mob, "getMCABrain");
        if (brainTarget != null) return brainTarget;
        return mob.getTarget();
    }

    /**
     * Removes the native attack target after the magic goal has captured it.
     * MCA's Brain then stops driving its melee approach/attack behaviours, while
     * InventorySpellGoal retains the hostile target independently for spell use.
     * This is called only while a valid magical loadout is present.
     */
    public static void clearPhysicalCombatTarget(Mob mob) {
        eraseBrainTarget(mob, "getBrain");
        eraseBrainTarget(mob, "getMCABrain");
        if (mob.getTarget() != null) mob.setTarget(null);
    }

    /** Restores a still-valid hostile target when the resident no longer has a magical loadout. */
    public static void restorePhysicalCombatTarget(Mob mob, LivingEntity target) {
        if (target == null || !target.isAlive() || target == mob || mob.isAlliedTo(target)) return;
        mob.setTarget(target);
        for (String getterName : new String[]{"getBrain", "getMCABrain"}) {
            try {
                Object brain = mob.getClass().getMethod(getterName).invoke(mob);
                Method set = brain.getClass().getMethod("setMemory", MemoryModuleType.class, Object.class);
                set.invoke(brain, MemoryModuleType.ATTACK_TARGET, target);
            } catch (ReflectiveOperationException | LinkageError ignored) { }
        }
    }

    private static void eraseBrainTarget(Mob mob, String getterName) {
        try {
            Method getter = mob.getClass().getMethod(getterName);
            Object brain = getter.invoke(mob);
            Method erase = brain.getClass().getMethod("eraseMemory", MemoryModuleType.class);
            erase.invoke(brain, MemoryModuleType.ATTACK_TARGET);
        } catch (ReflectiveOperationException | LinkageError ignored) { }
    }

    private static LivingEntity readBrainTarget(Mob mob, String getterName) {
        try {
            Method brainGetter = mob.getClass().getMethod(getterName);
            Object brain = brainGetter.invoke(mob);
            Method memoryGetter = brain.getClass().getMethod("getMemory", MemoryModuleType.class);
            Object result = memoryGetter.invoke(brain, MemoryModuleType.ATTACK_TARGET);
            if (result instanceof Optional<?> optional && optional.orElse(null) instanceof LivingEntity living) {
                return living;
            }
        } catch (ReflectiveOperationException | LinkageError ignored) { }
        return null;
    }

    public static boolean isGuard(Mob mob) {
        try {
            Object result = mob.getClass().getMethod("isGuard").invoke(mob);
            return result instanceof Boolean value && value;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return false;
        }
    }
}
