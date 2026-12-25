package com.samuel.mca_arcane_combat.magic;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;

/** Golem Magicka-inspired selection: category, range, mana, cooldown, validity and AoE context. */
public final class SpellSelector {
    private SpellSelector() {}

    public record Choice(InventoryMagicScanner.SpellEntry entry, LivingEntity target, double score, ItemStack castingItem) {}

    public static Choice choose(Mob caster, LivingEntity target, InventoryMagicScanner.Snapshot inventory,
                                MagicData data) {
        if (target == null || !target.isAlive() || !caster.hasLineOfSight(target)) return null;
        faceTarget(caster, target);
        double distance = caster.distanceTo(target);
        if (distance < 1.25 || distance > SpellPriorityConfig.MAX_CAST_RANGE.get()) return null;

        Choice best = null;
        for (InventoryMagicScanner.SpellEntry entry : inventory.spells()) {
            try {
                AbstractSpell spell = entry.spell();
                if (spell == null || spell == SpellRegistry.none() || !spell.isEnabled()
                        || spell.getCastType() == CastType.NONE) continue;

                SpellCategory category = SpellCategoryUtil.classify(spell);
                if (category == SpellCategory.SUPPORT || category == SpellCategory.UTILITY) continue;

                int level = Math.max(spell.getMinLevel(), Math.min(entry.level(), spell.getMaxLevel()));
                int manaCost = spell.getManaCost(level);
                if (manaCost > data.getMana() || data.getPlayerCooldowns().isOnCooldown(spell)) continue;

                // Iron's native pre-cast validator is the final authority on whether this NPC can cast it.
                ItemStack focus = inventory.staff() != null ? inventory.staff().stack()
                        : inventory.spellbook() != null ? inventory.spellbook().stack() : entry.sourceStack();
                data.setPlayerCastingItem(focus.copy());
                data.resetAdditionalCastData();
                data.setAdditionalCastData(new TargetEntityCastData(target));
                boolean valid;
                try {
                    valid = spell.checkPreCastConditions(caster.level(), level, caster, data);
                } catch (RuntimeException | LinkageError failure) {
                    valid = false;
                } finally {
                    data.resetAdditionalCastData();
                    data.setPlayerCastingItem(ItemStack.EMPTY);
                }
                if (!valid) continue;

                double score = score(category, level, distance, manaCost, caster, target);
                if (score < 0) continue;
                if (best == null || score > best.score()) {
                    best = new Choice(entry, target, score, focus.copy());
                }
            } catch (RuntimeException | LinkageError failure) {
                data.resetAdditionalCastData();
            }
        }
        return best;
    }

    private static void faceTarget(Mob caster, LivingEntity target) {
        Vec3 delta = target.getEyePosition().subtract(caster.getEyePosition());
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float yaw = (float) (Mth.atan2(delta.z, delta.x) * (180.0 / Math.PI)) - 90.0F;
        float pitch = (float) (-(Mth.atan2(delta.y, horizontal) * (180.0 / Math.PI)));
        caster.setYRot(yaw);
        caster.setYHeadRot(yaw);
        caster.setXRot(pitch);
    }

    private static double score(SpellCategory category, int level, double distance, int manaCost,
                               Mob caster, LivingEntity target) {
        double maxRange = SpellPriorityConfig.MAX_CAST_RANGE.get();
        double preferredRange = 10.0;
        switch (category) {
            case MELEE -> {
                maxRange = 5.5;
                preferredRange = SpellPriorityConfig.MELEE_PREFERRED_RANGE.get();
            }
            case PROJECTILE -> preferredRange = SpellPriorityConfig.RANGED_PREFERRED_RANGE.get();
            case AREA -> preferredRange = Math.min(12.0, SpellPriorityConfig.RANGED_PREFERRED_RANGE.get());
            case CONTROL -> preferredRange = 12.0;
            case SUMMON -> preferredRange = 10.0;
            default -> { }
        }
        if (distance > maxRange) return -1;

        double rangeScore = 1.0 - Math.min(1.0, Math.abs(distance - preferredRange) / maxRange);
        double manaScore = 1.0 / (1.0 + manaCost * SpellPriorityConfig.MANA_COST_WEIGHT.get());
        double levelScore = Math.min(1.0, level * SpellPriorityConfig.LEVEL_WEIGHT.get());
        double areaBonus = 0.0;

        if (category == SpellCategory.AREA) {
            var nearby = target.level().getEntitiesOfClass(LivingEntity.class,
                    target.getBoundingBox().inflate(SpellPriorityConfig.AREA_RADIUS.get()),
                    e -> e != target && e != caster && e.isAlive());
            boolean protectedBystander = nearby.stream().anyMatch(e ->
                    caster.isAlliedTo(e) || e instanceof Player || e instanceof IronGolem || e instanceof AbstractVillager || isMcaResident(e));
            if (protectedBystander) return -1;
            long extraEnemies = nearby.stream().filter(e -> !caster.isAlliedTo(e)).count();
            areaBonus = Math.min(0.35, extraEnemies * SpellPriorityConfig.AREA_TARGET_BONUS.get());
        }
        return rangeScore * 2.0 + manaScore + levelScore + areaBonus;
    }

    private static boolean isMcaResident(LivingEntity entity) {
        var id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        return id != null && "mca".equals(id.getNamespace());
    }
}
