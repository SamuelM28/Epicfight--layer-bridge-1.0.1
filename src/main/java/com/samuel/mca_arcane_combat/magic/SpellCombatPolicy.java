package com.samuel.mca_arcane_combat.magic;

/**
 * Centralizes the requested weapon priority. The MCA goal adapter will consult this
 * before allowing the vanilla melee attack goal to select a sword.
 */
public final class SpellCombatPolicy {
    private SpellCombatPolicy() {}

    public enum Decision {
        PRIORITIZE_SPELLS,
        ALLOW_MELEE_FALLBACK
    }

    public static Decision decide(boolean hasSpellbook, boolean hasStaff, boolean hasUsableSpell,
                                  boolean enoughMana, boolean offCooldown, boolean validRange) {
        boolean hasMagicFocus = hasSpellbook || hasStaff;
        boolean canActuallyCast = hasUsableSpell && enoughMana && offCooldown && validRange;
        return hasMagicFocus && canActuallyCast
                ? Decision.PRIORITIZE_SPELLS
                : Decision.ALLOW_MELEE_FALLBACK;
    }
}
