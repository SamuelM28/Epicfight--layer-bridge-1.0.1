package com.samuel.mca_arcane_combat.magic;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import net.minecraft.nbt.CompoundTag;

/** Per-resident mana and cooldown state, persisted with Forge capability data. */
public final class SpellcasterData {
    private MagicData magicData = createMagicData();
    private int regenTicker;

    private static MagicData createMagicData() {
        MagicData data = new MagicData(true);
        data.setMana(SpellPriorityConfig.MAX_MANA.get().floatValue());
        return data;
    }
    public MagicData magic() { return magicData; }

    public void tick() {
        magicData.getPlayerCooldowns().tick(1);
        if (++regenTicker >= 20) {
            regenTicker = 0;
            magicData.setMana(Math.min(SpellPriorityConfig.MAX_MANA.get().floatValue(), magicData.getMana() + SpellPriorityConfig.MANA_REGEN_PER_SECOND.get().floatValue()));
        }
    }

    public void save(CompoundTag tag) {
        tag.putFloat("Mana", magicData.getMana());
        tag.putInt("RegenTicker", regenTicker);
    }

    public void load(CompoundTag tag) {
        magicData = createMagicData();
        if (tag.contains("Mana")) magicData.setMana(tag.getFloat("Mana"));
        regenTicker = tag.getInt("RegenTicker");
    }
}
