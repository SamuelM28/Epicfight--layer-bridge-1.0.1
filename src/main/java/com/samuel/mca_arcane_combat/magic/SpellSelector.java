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

/** Selects the best currently-available spell; cooldowns remain per spell in Iron's MagicData. */
public final class SpellSelector {
    private SpellSelector() {}
    public record Choice(InventoryMagicScanner.SpellEntry entry, LivingEntity target, double score, ItemStack castingItem) {}

    public static Choice choose(Mob caster, LivingEntity enemy, InventoryMagicScanner.Snapshot inventory, MagicData data) {
        if (inventory == null || inventory.spells().isEmpty()) return null;
        boolean enemyValid = enemy != null && enemy.isAlive() && enemy != caster && !caster.isAlliedTo(enemy);
        if (enemyValid) faceTarget(caster, enemy);
        double enemyDistance = enemyValid ? caster.distanceTo(enemy) : Double.MAX_VALUE;
        boolean needsHealing = caster.getHealth() <= caster.getMaxHealth() * SpellPriorityConfig.SUPPORT_HEALTH_THRESHOLD.get();
        Choice best = null;
        for (InventoryMagicScanner.SpellEntry entry : inventory.spells()) {
            try {
                AbstractSpell spell = entry.spell();
                if (spell == null || spell == SpellRegistry.none() || !spell.isEnabled()
                        || spell.getCastType() == CastType.NONE) continue;
                SpellCategory category = SpellCategoryUtil.classify(spell);
                boolean support = category == SpellCategory.SUPPORT;
                boolean healing = SpellCategoryUtil.isHealing(spell);
                if (category == SpellCategory.UTILITY || (healing && !needsHealing)) continue;
                if (!support && (!enemyValid || !caster.hasLineOfSight(enemy)
                        || enemyDistance > SpellPriorityConfig.MAX_CAST_RANGE.get() || enemyDistance < 1.25)) continue;

                LivingEntity spellTarget = support ? caster : enemy;
                int level = Math.max(spell.getMinLevel(), Math.min(entry.level(), spell.getMaxLevel()));
                float manaCost = SpellCastSession.requiredManaForCast(spell, level, caster);
                if (manaCost > data.getMana() || data.getPlayerCooldowns().isOnCooldown(spell)) continue;
                ItemStack focus = entry.sourceStack();
                data.setPlayerCastingItem(focus.copy());
                data.resetAdditionalCastData();
                data.setAdditionalCastData(new TargetEntityCastData(spellTarget));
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
                double score = support
                        ? (healing ? 3.5 : 2.6) + (1.0 - caster.getHealth() / Math.max(1.0F, caster.getMaxHealth())) * 2.0 - manaCost * 0.002
                        : score(category, level, enemyDistance, manaCost, caster, enemy);
                if (score >= 0 && (best == null || score > best.score()))
                    best = new Choice(entry, spellTarget, score, focus.copy());
            } catch (RuntimeException | LinkageError failure) {
                data.resetAdditionalCastData();
                data.setPlayerCastingItem(ItemStack.EMPTY);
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

    private static double score(SpellCategory category, int level, double distance, float manaCost,
                               Mob caster, LivingEntity target) {
        double maxRange = SpellPriorityConfig.MAX_CAST_RANGE.get();
        double preferredRange = 10.0;
        switch (category) {
            case MELEE -> { maxRange = 5.5; preferredRange = SpellPriorityConfig.MELEE_PREFERRED_RANGE.get(); }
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
            // Never choose an area spell whose primary target is itself protected.
            // Players and MCA/Heartstead residents remain protected even when hostile.
            if (target instanceof Player || target instanceof IronGolem
                    || target instanceof AbstractVillager || isMcaResident(target)
                    || caster.isAlliedTo(target)) return -1;
            var nearby = target.level().getEntitiesOfClass(LivingEntity.class,
                    target.getBoundingBox().inflate(SpellPriorityConfig.AREA_RADIUS.get()),
                    e -> e != target && e != caster && e.isAlive());
            boolean protectedBystander = nearby.stream().anyMatch(e ->
                    caster.isAlliedTo(e) || e instanceof Player || e instanceof IronGolem
                            || e instanceof AbstractVillager || isMcaResident(e));
            if (protectedBystander) return -1;
            long extraEnemies = nearby.stream().filter(e -> !caster.isAlliedTo(e)).count();
            areaBonus = Math.min(0.35, extraEnemies * SpellPriorityConfig.AREA_TARGET_BONUS.get());
        }
        return rangeScore * 2.0 + manaScore + levelScore + areaBonus;
    }

    private static boolean isMcaResident(LivingEntity entity) {
        return SpellcasterCapability.isMcaResident(entity);
    }
}
