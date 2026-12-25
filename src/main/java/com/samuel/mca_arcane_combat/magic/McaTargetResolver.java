package com.samuel.mca_arcane_combat.magic;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import java.lang.reflect.Method;
import java.util.Optional;

/** Reads the vanilla Brain ATTACK_TARGET used by MCA guards, then falls back to Mob#getTarget. */
public final class McaTargetResolver {
    private McaTargetResolver() {}

    public static LivingEntity target(Mob mob) {
        // MCA's combat walk/restore logic reads ATTACK_TARGET from the vanilla Brain,
        // not from its separate VillagerBrain wrapper.
        LivingEntity brainTarget = readBrainTarget(mob, "getBrain");
        if (brainTarget != null) return brainTarget;
        brainTarget = readBrainTarget(mob, "getMCABrain");
        if (brainTarget != null) return brainTarget;
        return mob.getTarget();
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
