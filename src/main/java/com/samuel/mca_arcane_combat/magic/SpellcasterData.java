package com.samuel.mca_arcane_combat.magic;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashSet;
import java.util.Set;

/** Per-resident spellbook slot, mana, cooldown state and spell rotation memory. */
public final class SpellcasterData {
    private static final String USED_SPELLS_TAG = "UsedSpells";
    private MagicData magicData = createMagicData();
    private ItemStack spellbook = ItemStack.EMPTY;
    private int regenTicker;
    private final Set<String> usedSpellIds = new LinkedHashSet<>();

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

    /** Remove spells no longer available and restart only after every current option was used. */
    public void prepareSpellCycle(Set<String> availableSpellIds) {
        usedSpellIds.retainAll(availableSpellIds);
        if (!availableSpellIds.isEmpty() && usedSpellIds.containsAll(availableSpellIds)) {
            usedSpellIds.clear();
        }
    }

    public boolean hasUsedSpell(String spellId) {
        return usedSpellIds.contains(spellId);
    }

    /** Called only after Iron's onCast successfully executes. */
    public void recordSuccessfulSpell(String spellId) {
        if (spellId != null && !spellId.isBlank()) usedSpellIds.add(spellId);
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
        ListTag used = new ListTag();
        for (String spellId : usedSpellIds) used.add(StringTag.valueOf(spellId));
        tag.put(USED_SPELLS_TAG, used);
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
        usedSpellIds.clear();
        if (tag.contains(USED_SPELLS_TAG, 9)) {
            ListTag used = tag.getList(USED_SPELLS_TAG, 8);
            for (int i = 0; i < used.size(); i++) usedSpellIds.add(used.getString(i));
        }
        spellbook = tag.contains("ArcaneSlot", 10) ? ItemStack.of(tag.getCompound("ArcaneSlot")) : ItemStack.EMPTY;
    }
}
