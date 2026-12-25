package com.samuel.mca_arcane_combat.magic;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import java.lang.reflect.Method;
import java.util.Optional;

/** Reads MCA guard brain's ATTACK_TARGET without linking to MCA's changing package names. */
public final class McaTargetResolver {
    private McaTargetResolver() {}

    public static LivingEntity target(Mob mob) {
        try {
            Method brainGetter = mob.getClass().getMethod("getMCABrain");
            Object brain = brainGetter.invoke(mob);
            Method memoryGetter = brain.getClass().getMethod("getMemory", MemoryModuleType.class);
            Object result = memoryGetter.invoke(brain, MemoryModuleType.ATTACK_TARGET);
            if (result instanceof Optional<?> optional && optional.orElse(null) instanceof LivingEntity living) {
                return living;
            }
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // Some MCA builds expose the target only through the vanilla Mob target field.
        }
        return mob.getTarget();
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
