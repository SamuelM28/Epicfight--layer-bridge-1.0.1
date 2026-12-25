package com.samuel.mca_arcane_combat.magic;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import java.util.Locale;

/** Spell selection inspired by Golem Magicka: range, cost, cooldown, target validity and AoE context. */
public final class SpellSelector {
    private SpellSelector() {}

    public record Choice(InventoryMagicScanner.SpellEntry entry, LivingEntity target, double score) {}

    public static Choice choose(Mob caster, LivingEntity target, InventoryMagicScanner.Snapshot inventory,
                                MagicData data) {
        if (target == null || !target.isAlive() || !caster.hasLineOfSight(target)) return null;
        faceTarget(caster, target);
        double distance = caster.distanceTo(target);
        if (distance < 1.25 || distance > 26.0) return null;

        Choice best = null;
        for (InventoryMagicScanner.SpellEntry entry : inventory.spells()) {
          try {
            AbstractSpell spell = entry.spell();
            if (spell == null || spell == SpellRegistry.none() || !spell.isEnabled() || spell.getCastType() == CastType.NONE) continue;
            int level = Math.max(spell.getMinLevel(), Math.min(entry.level(), spell.getMaxLevel()));
            int manaCost = spell.getManaCost(level);
            if (manaCost > data.getMana() || data.getPlayerCooldowns().isOnCooldown(spell)) continue;
            // Offensive combat selection never aims self/ally utility spells at a hostile target.
            if (isDefensiveOrUtility(spell)) continue;

            // Let the spell's own pre-cast validation decide whether this NPC/target combination works.
            data.resetAdditionalCastData();
            data.setAdditionalCastData(new TargetEntityCastData(target));
            boolean valid;
            try {
                valid = spell.checkPreCastConditions(caster.level(), level, caster, data);
            } catch (RuntimeException | LinkageError failure) {
                valid = false;
            } finally {
                data.resetAdditionalCastData();
            }
            if (!valid) continue;

            double score = score(spell, level, distance, manaCost, caster, target);
            if (score < 0) continue;
            if (best == null || score > best.score()) best = new Choice(entry, target, score);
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

    private static double score(AbstractSpell spell, int level, double distance, int manaCost,
                                Mob caster, LivingEntity target) {
        String id = spell.getSpellResource().getPath().toLowerCase(Locale.ROOT);
        double preferred = 10.0;
        double maxRange = 26.0;
        if (contains(id, "touch", "strike", "slash", "melee", "smite")) {
            preferred = 2.5;
            maxRange = 5.0;
        } else if (contains(id, "beam", "ray", "bolt", "missile", "projectile", "arrow", "fireball")) {
            preferred = 15.0;
        }
        if (distance > maxRange) return -1;
        double rangeScore = 1.0 - Math.min(1.0, Math.abs(distance - preferred) / maxRange);
        double manaScore = 1.0 / (1.0 + manaCost * 0.035);
        double levelScore = Math.min(1.0, level * 0.08);
        double aoeBonus = 0.0;
        if (contains(id, "storm", "nova", "burst", "wave", "explosion", "meteor", "volley")) {
            var nearby = target.level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(4.5),
                    e -> e != target && e != caster && e.isAlive());
            // Avoid choosing area spells when nearby residents, players, golems or known allies could be hit.
            boolean protectedBystander = nearby.stream().anyMatch(e ->
                    caster.isAlliedTo(e) || e instanceof Player || e instanceof IronGolem || isMcaResident(e));
            if (protectedBystander) return -1;
            long extraEnemies = nearby.stream().filter(e -> !caster.isAlliedTo(e)).count();
            aoeBonus = Math.min(0.35, extraEnemies * 0.09);
        }
        return rangeScore * 2.0 + manaScore + levelScore + aoeBonus;
    }

    private static boolean isMcaResident(LivingEntity entity) {
        var id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        return id != null && "mca".equals(id.getNamespace());
    }

    private static boolean isDefensiveOrUtility(AbstractSpell spell) {
        String id = spell.getSpellResource().getPath().toLowerCase(Locale.ROOT);
        return contains(id, "heal", "healing", "oakskin", "shield", "ward", "haste",
                "invisibility", "light", "teleport", "blink", "mana", "replenish");
    }

    private static boolean contains(String text, String... parts) {
        for (String part : parts) if (text.contains(part)) return true;
        return false;
    }
}
