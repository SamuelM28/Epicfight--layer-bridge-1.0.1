package com.samuel.mca_arcane_combat.mixin;

import com.samuel.mca_arcane_combat.magic.SpellcasterCapability;
import com.samuel.mca_arcane_combat.magic.SpellcasterData;
import io.redspace.ironsspellbooks.api.entity.IMagicEntity;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.capabilities.magic.SyncedSpellData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Makes an MCA resident expose the same IMagicEntity contract Iron's uses for its own spellcasting mobs.
 * The actual mana/cooldown object is the addon's persistent entity capability.
 */
@Pseudo
@Mixin(targets = "forge.net.conczin.mca.entity.VillagerEntityMCA", remap = false)
public abstract class McaVillagerMagicMixin implements IMagicEntity {
    @Unique private MagicData mcaArcane$fallbackData = new MagicData(true);
    @Unique private AbstractSpell mcaArcane$activeSpell;
    @Unique private int mcaArcane$activeLevel;
    @Unique private boolean mcaArcane$usedSingleAttack;

    @Shadow public abstract ItemStack getItemBySlot(EquipmentSlot slot);

    @Unique
    private LivingEntity mcaArcane$self() { return (LivingEntity) (Object) this; }

    @Override
    public MagicData getMagicData() {
        final MagicData[] result = new MagicData[1];
        mcaArcane$self().getCapability(SpellcasterCapability.DATA).ifPresent(data -> result[0] = data.magic());
        return result[0] == null ? mcaArcane$fallbackData : result[0];
    }

    @Override public void setSyncedSpellData(SyncedSpellData data) { getMagicData().setSyncedData(data); }
    @Override public boolean isCasting() { return getMagicData().isCasting(); }

    @Override
    public void initiateCastSpell(AbstractSpell spell, int level) {
        if (spell == null || getMagicData().isCasting()) return;
        mcaArcane$activeSpell = spell;
        mcaArcane$activeLevel = level;
        MagicData data = getMagicData();
        data.initiateCast(spell, level, spell.getEffectiveCastTime(level, mcaArcane$self()), CastSource.MOB, "mainhand");
        spell.onServerPreCast(mcaArcane$self().level(), level, mcaArcane$self(), data);
    }

    @Override
    public void castComplete() {
        AbstractSpell spell = mcaArcane$activeSpell;
        if (spell == null) return;
        MagicData data = getMagicData();
        try {
            data.addMana(-spell.getManaCost(mcaArcane$activeLevel));
            data.getPlayerCooldowns().addCooldown(spell, Math.max(1, spell.getSpellCooldown()));
            spell.onCast(mcaArcane$self().level(), mcaArcane$activeLevel, mcaArcane$self(), CastSource.MOB, data);
            spell.onServerCastComplete(mcaArcane$self().level(), mcaArcane$activeLevel, mcaArcane$self(), data, false);
        } finally {
            mcaArcane$activeSpell = null;
            data.resetCastingState();
        }
    }

    @Override
    public void cancelCast() {
        AbstractSpell spell = mcaArcane$activeSpell;
        MagicData data = getMagicData();
        try {
            if (spell != null) spell.onServerCastComplete(mcaArcane$self().level(), mcaArcane$activeLevel, mcaArcane$self(), data, true);
        } finally {
            mcaArcane$activeSpell = null;
            data.resetCastingState();
            data.resetAdditionalCastData();
        }
    }

    @Override public void notifyDangerousProjectile(Projectile projectile) {}
    @Override public boolean setTeleportLocationBehindTarget(int distance) { return false; }
    @Override public void setBurningDashDirectionData() {}
    @Override public boolean isDrinkingPotion() { return false; }
    @Override public boolean getHasUsedSingleAttack() { return mcaArcane$usedSingleAttack; }
    @Override public void setHasUsedSingleAttack(boolean value) { mcaArcane$usedSingleAttack = value; }
    @Override public void startDrinkingPotion() {}
}
