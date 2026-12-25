package com.samuel.mca_arcane_combat.magic;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import net.minecraft.nbt.CompoundTag;

/** Per-resident mana and cooldown state, persisted with Forge capability data. */
public final class SpellcasterData {
    private MagicData magicData = createMagicData();
    private int regenTicker;

    private static MagicData createMagicData() {
        MagicData data = new MagicData(true);
        data.setMana((float) SpellPriorityConfig.MAX_MANA.get());
        return data;
    }
    public MagicData magic() { return magicData; }

    public void tick() {
        magicData.getPlayerCooldowns().tick(1);
        if (++regenTicker >= 20) {
            regenTicker = 0;
            magicData.setMana(Math.min((float) SpellPriorityConfig.MAX_MANA.get(), magicData.getMana() + (float) SpellPriorityConfig.MANA_REGEN_PER_SECOND.get()));
        }
    }

    public void save(CompoundTag tag) {
        CompoundTag magic = new CompoundTag();
        magicData.saveNBTData(magic);
        tag.put("MagicData", magic);
        tag.putInt("RegenTicker", regenTicker);
    }

    public void load(CompoundTag tag) {
        if (tag.contains("MagicData")) {
            magicData = new MagicData(true);
            magicData.loadNBTData(tag.getCompound("MagicData"));
            if (magicData.isCasting()) magicData.resetCastingState();
        }
        regenTicker = tag.getInt("RegenTicker");
    }
}
