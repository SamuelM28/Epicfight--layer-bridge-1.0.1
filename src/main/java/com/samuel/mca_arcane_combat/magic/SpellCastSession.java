package com.samuel.mca_arcane_combat.magic;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

/** Drives Iron's server cast lifecycle with Golem Magicka-style pulse costs for channelled spells. */
public final class SpellCastSession {
    private final Mob caster;
    private final LivingEntity target;
    private final AbstractSpell spell;
    private final int spellLevel;
    private final MagicData data;
    private final ItemStack castingItem;
    private final float manaPerPulse;
    private final int cooldownTicks;
    private boolean active;
    private boolean continuousPulseFired;
    private boolean successfulCastRecorded;

    public SpellCastSession(Mob caster, SpellSelector.Choice choice, MagicData data) {
        this.caster = caster;
        this.target = choice.target();
        this.spell = choice.entry().spell();
        this.spellLevel = Math.max(spell.getMinLevel(), Math.min(choice.entry().level(), spell.getMaxLevel()));
        this.data = data;
        this.castingItem = choice.castingItem() == null ? ItemStack.EMPTY : choice.castingItem().copy();
        int recasts = Math.max(1, spell.getRecastCount(1, caster));
        // Continuous casts pay one normal spell-cost pulse every 10 ticks.
        this.manaPerPulse = spell.getManaCost(spellLevel) / (float) recasts;
        this.cooldownTicks = Math.max(1, spell.getSpellCooldown() / recasts);
    }

    public static float requiredManaForCast(AbstractSpell spell, int level, LivingEntity caster) {
        int recasts = Math.max(1, spell.getRecastCount(1, caster));
        return spell.getManaCost(level) / (float) recasts;
    }

    public boolean start() {
        if (active || target == null || !target.isAlive() || !caster.hasLineOfSight(target)) return false;
        data.setPlayerCastingItem(castingItem);
        data.resetAdditionalCastData();
        data.setAdditionalCastData(new TargetEntityCastData(target));
        try {
            if (!spell.checkPreCastConditions(caster.level(), spellLevel, caster, data)
                    || data.getMana() < manaPerPulse || data.getPlayerCooldowns().isOnCooldown(spell)) {
                clearCastingContext();
                return false;
            }
            int castTime = Math.max(0, spell.getEffectiveCastTime(spellLevel, caster));
            data.initiateCast(spell, spellLevel, castTime, CastSource.MOB, "mainhand");
            spell.onServerPreCast(caster.level(), spellLevel, caster, data);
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
                    || caster.distanceTo(target) > SpellPriorityConfig.MAX_CAST_RANGE.get()
                    || spell.shouldAIStopCasting(spellLevel, caster, target)) {
                cancel();
                return false;
            }
            spell.onServerCastTick(caster.level(), spellLevel, caster, data);
            data.handleCastDuration();

            if (spell.getCastType() == CastType.CONTINUOUS && caster.tickCount % 10 == 0) {
                if (data.getMana() < manaPerPulse) {
                    finish(false);
                    return false;
                }
                data.addMana(-manaPerPulse);
                spell.onCast(caster.level(), spellLevel, caster, CastSource.MOB, data);
                continuousPulseFired = true;
                recordSuccessfulCast();
            }
            if (data.getCastDurationRemaining() <= 0) finish(false);
            return active;
        } catch (RuntimeException | LinkageError failure) {
            cancel();
            return false;
        }
    }

    private void finish(boolean cancelled) {
        try {
            if (!cancelled) {
                if (spell.getCastType() != CastType.CONTINUOUS || !continuousPulseFired) {
                    if (data.getMana() < manaPerPulse) {
                        cancelled = true;
                    } else {
                        data.addMana(-manaPerPulse);
                        spell.onCast(caster.level(), spellLevel, caster, CastSource.MOB, data);
                        recordSuccessfulCast();
                    }
                }
                if (!cancelled) data.getPlayerCooldowns().addCooldown(spell, cooldownTicks);
            }
            spell.onServerCastComplete(caster.level(), spellLevel, caster, data, cancelled);
        } catch (RuntimeException | LinkageError failure) {
            data.resetCastingState();
        } finally {
            clearCastingContext();
            active = false;
        }
    }

    private void recordSuccessfulCast() {
        if (successfulCastRecorded) return;
        caster.getCapability(SpellcasterCapability.DATA).ifPresent(capability ->
                capability.recordSuccessfulSpell(spell.getSpellResource().toString()));
        successfulCastRecorded = true;
    }

    private void clearCastingContext() {
        data.resetAdditionalCastData();
        data.setPlayerCastingItem(ItemStack.EMPTY);
        data.resetCastingState();
    }

    public void cancel() {
        if (active) finish(true);
        else clearCastingContext();
    }

    public boolean isActive() { return active; }
}
