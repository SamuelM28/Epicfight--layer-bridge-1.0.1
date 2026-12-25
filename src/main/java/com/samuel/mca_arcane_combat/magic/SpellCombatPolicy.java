package com.samuel.mca_arcane_combat.magic;

/** The melee fallback is disabled as long as a combat spell remains in an inventory focus. */
public final class SpellCombatPolicy {
    private SpellCombatPolicy() {}

    public enum Decision {
        PRIORITIZE_SPELLS,
        ALLOW_MELEE_FALLBACK
    }

    public static Decision decide(boolean hasSpellbook, boolean hasStaff, boolean hasCombatSpell) {
        return (hasSpellbook || hasStaff) && hasCombatSpell
                ? Decision.PRIORITIZE_SPELLS
                : Decision.ALLOW_MELEE_FALLBACK;
    }
}
