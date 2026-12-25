package com.samuel.mca_arcane_combat.magic;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** Per-resident spellbook slot, mana and persistent Iron's cooldown state. */
public final class SpellcasterData {
    private MagicData magicData = createMagicData();
    private ItemStack spellbook = ItemStack.EMPTY;
    private int regenTicker;

    private static MagicData createMagicData() {
        MagicData data = new MagicData(true);
        data.setMana(SpellPriorityConfig.MAX_MANA.get().floatValue());
        return data;
    }

    public MagicData magic() { return magicData; }

    /** Dedicated arcane slot; deliberately separate from MCA/Heartstead inventory. */
    public ItemStack getSpellbook() { return spellbook; }

    public void setSpellbook(ItemStack stack) {
        spellbook = stack == null ? ItemStack.EMPTY : stack.copy();
    }

    public ItemStack removeSpellbook() {
        ItemStack result = spellbook;
        spellbook = ItemStack.EMPTY;
        return result;
    }

    public void tick() {
        magicData.getPlayerCooldowns().tick(1);
        if (++regenTicker >= 20) {
            regenTicker = 0;
            magicData.setMana(Math.min(SpellPriorityConfig.MAX_MANA.get().floatValue(),
                    magicData.getMana() + SpellPriorityConfig.MANA_REGEN_PER_SECOND.get().floatValue()));
        }
    }

    public void save(CompoundTag tag) {
        tag.putFloat("Mana", magicData.getMana());
        tag.putInt("RegenTicker", regenTicker);
        tag.put("SpellCooldowns", magicData.getPlayerCooldowns().saveNBTData());
        if (!spellbook.isEmpty()) tag.put("ArcaneSlot", spellbook.save(new CompoundTag()));
        else tag.remove("ArcaneSlot");
    }

    public void load(CompoundTag tag) {
        magicData = createMagicData();
        if (tag.contains("Mana")) magicData.setMana(tag.getFloat("Mana"));
        regenTicker = tag.getInt("RegenTicker");
        if (tag.contains("SpellCooldowns", 9)) {
            magicData.getPlayerCooldowns().loadNBTData(tag.getList("SpellCooldowns", 10));
        }
        spellbook = tag.contains("ArcaneSlot", 10) ? ItemStack.of(tag.getCompound("ArcaneSlot")) : ItemStack.EMPTY;
    }
}
