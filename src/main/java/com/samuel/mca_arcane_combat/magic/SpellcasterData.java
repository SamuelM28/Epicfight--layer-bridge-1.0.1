package com.samuel.mca_arcane_combat.magic;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import net.minecraft.nbt.CompoundTag;

/** Per-resident mana and cooldown state, persisted with Forge's entity capability data. */
public final class SpellcasterData {
    private static final float STARTING_MANA = 100.0F;
    private static final float MAX_MANA = 100.0F;
    private static final float REGEN_PER_SECOND = 4.0F;

    private MagicData magicData = createMagicData();
    private int regenTicker;

    private static MagicData createMagicData() {
        MagicData data = new MagicData(true);
        data.setMana(STARTING_MANA);
        return data;
    }

    public MagicData magic() {
        return magicData;
    }

    public void tick() {
        magicData.getPlayerCooldowns().tick(1);
        if (++regenTicker >= 20) {
            regenTicker = 0;
            magicData.setMana(Math.min(MAX_MANA, magicData.getMana() + REGEN_PER_SECOND));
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
            // Iron's does not persist the full in-progress channel; never resume a half-cast.
            if (magicData.isCasting()) magicData.resetCastingState();
        }
        regenTicker = tag.getInt("RegenTicker");
    }
}
