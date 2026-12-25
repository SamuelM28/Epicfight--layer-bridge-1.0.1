package com.samuel.mca_arcane_combat.magic;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** Drives Iron's native mob-cast lifecycle, including charge/channel ticks and mana/cooldown costs. */
public final class SpellCastSession {
    private final Mob caster;
    private final LivingEntity target;
    private final AbstractSpell spell;
    private final int spellLevel;
    private final MagicData data;
    private boolean active;

    public SpellCastSession(Mob caster, SpellSelector.Choice choice, MagicData data) {
        this.caster = caster;
        this.target = choice.target();
        this.spell = choice.entry().spell();
        this.spellLevel = Math.max(spell.getMinLevel(), Math.min(choice.entry().level(), spell.getMaxLevel()));
        this.data = data;
    }

    public boolean start() {
        if (active || target == null || !target.isAlive() || !caster.hasLineOfSight(target)) return false;
        data.resetAdditionalCastData();
        data.setAdditionalCastData(new TargetEntityCastData(target));
        try {
            if (!spell.checkPreCastConditions(caster.level(), spellLevel, caster, data)) {
                data.resetAdditionalCastData();
                return false;
            }
            int manaCost = spell.getManaCost(spellLevel);
            if (data.getMana() < manaCost || data.getPlayerCooldowns().isOnCooldown(spell)) {
                data.resetAdditionalCastData();
                return false;
            }
            int castTime = Math.max(0, spell.getEffectiveCastTime(spellLevel, caster));
            data.initiateCast(spell, spellLevel, castTime, CastSource.MOB, "mainhand");
            spell.onServerPreCast(caster.level(), spellLevel, caster, data);
            data.addMana(-manaCost);
            data.getPlayerCooldowns().addCooldown(spell, Math.max(1, spell.getSpellCooldown()));
            caster.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            active = true;
            if (castTime <= 0 || spell.getCastType() == CastType.INSTANT) finish(false);
            return true;
        } catch (RuntimeException | LinkageError failure) {
            cancel();
            return false;
        }
    }

    public boolean tick() {
        if (!active) return false;
        try {
            if (!caster.isAlive() || caster.isRemoved() || !target.isAlive() || !caster.hasLineOfSight(target)
                    || spell.shouldAIStopCasting(spellLevel, caster, target)) {
                cancel();
                return false;
            }
            spell.onServerCastTick(caster.level(), spellLevel, caster, data);
            data.handleCastDuration();
            if (data.getCastDurationRemaining() <= 0) finish(false);
            return active;
        } catch (RuntimeException | LinkageError failure) {
            cancel();
            return false;
        }
    }

    private void finish(boolean cancelled) {
        try {
            if (!cancelled) spell.onCast(caster.level(), spellLevel, caster, CastSource.MOB, data);
            spell.onServerCastComplete(caster.level(), spellLevel, caster, data, cancelled);
        } catch (RuntimeException | LinkageError failure) {
            data.resetCastingState();
        } finally {
            data.resetAdditionalCastData();
            active = false;
        }
    }

    public void cancel() {
        if (active) finish(true);
        else {
            data.resetCastingState();
            data.resetAdditionalCastData();
        }
    }

    public boolean isActive() { return active; }
}
