package com.samuel.mca_arcane_combat.magic;

import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import java.util.Locale;

/** Lightweight spell categorization for NPC decision-making. */
public final class SpellCategoryUtil {
    private SpellCategoryUtil() {}
    public static SpellCategory classify(AbstractSpell spell) {
        String id = spell.getSpellResource().getPath().toLowerCase(Locale.ROOT);
        if (contains(id, "heal", "healing", "regeneration", "blessing_of_life", "oakskin", "shield", "ward", "haste", "invisibility", "barrier", "protect", "armor", "resistance", "fortify", "absorb")) return SpellCategory.SUPPORT;
        if (contains(id, "teleport", "blink", "light", "mana", "replenish", "cleanse", "purify")) return SpellCategory.UTILITY;
        if (contains(id, "touch", "strike", "slash", "melee", "smite")) return SpellCategory.MELEE;
        if (contains(id, "storm", "nova", "burst", "wave", "explosion", "meteor", "volley", "barrage")) return SpellCategory.AREA;
        if (contains(id, "summon", "raise_dead", "conjure", "familiar")) return SpellCategory.SUMMON;
        if (contains(id, "slow", "root", "freeze", "stun", "bind", "curse", "fear")) return SpellCategory.CONTROL;
        if (contains(id, "beam", "ray", "bolt", "missile", "projectile", "arrow", "fireball", "spear")) return SpellCategory.PROJECTILE;
        return SpellCategory.UNKNOWN;
    }
    public static boolean isHealing(AbstractSpell spell) {
        String id = spell.getSpellResource().getPath().toLowerCase(Locale.ROOT);
        return contains(id, "heal", "healing", "regeneration", "blessing_of_life");
    }
    private static boolean contains(String value, String... fragments) {
        for (String fragment : fragments) if (value.contains(fragment)) return true;
        return false;
    }
}
