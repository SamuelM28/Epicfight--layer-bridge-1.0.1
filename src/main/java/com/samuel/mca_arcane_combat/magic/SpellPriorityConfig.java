package com.samuel.mca_arcane_combat.magic;

import net.minecraftforge.common.ForgeConfigSpec;

/** Configurable equivalents of Golem Magicka's spell-priority tuning values. */
public final class SpellPriorityConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue MAX_CAST_RANGE;
    public static final ForgeConfigSpec.DoubleValue MELEE_PREFERRED_RANGE;
    public static final ForgeConfigSpec.DoubleValue RANGED_PREFERRED_RANGE;
    public static final ForgeConfigSpec.DoubleValue AREA_RADIUS;
    public static final ForgeConfigSpec.DoubleValue MANA_COST_WEIGHT;
    public static final ForgeConfigSpec.DoubleValue LEVEL_WEIGHT;
    public static final ForgeConfigSpec.DoubleValue AREA_TARGET_BONUS;
    public static final ForgeConfigSpec.DoubleValue SUPPORT_HEALTH_THRESHOLD;
    public static final ForgeConfigSpec.DoubleValue MAX_MANA;
    public static final ForgeConfigSpec.DoubleValue MANA_REGEN_PER_SECOND;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("spell_selection");
        MAX_CAST_RANGE = builder.comment("Maximum default target distance for spell selection.")
                .defineInRange("max_cast_range", 26.0, 4.0, 64.0);
        MELEE_PREFERRED_RANGE = builder.comment("Preferred target distance for melee/range-limited spells.")
                .defineInRange("melee_preferred_range", 2.5, 1.0, 6.0);
        RANGED_PREFERRED_RANGE = builder.comment("Preferred target distance for projectile spells.")
                .defineInRange("ranged_preferred_range", 15.0, 4.0, 40.0);
        AREA_RADIUS = builder.comment("Radius used to estimate nearby targets and protected bystanders for area spells.")
                .defineInRange("area_radius", 4.5, 2.0, 12.0);
        MANA_COST_WEIGHT = builder.comment("Lower values make expensive spells less penalized.")
                .defineInRange("mana_cost_weight", 0.035, 0.0, 1.0);
        LEVEL_WEIGHT = builder.comment("Weight added for a spell's level.")
                .defineInRange("level_weight", 0.08, 0.0, 1.0);
        AREA_TARGET_BONUS = builder.comment("Score bonus for each additional hostile near the main target.")
                .defineInRange("area_target_bonus", 0.09, 0.0, 1.0);
        SUPPORT_HEALTH_THRESHOLD = builder.comment("Resident uses healing/support spells below this fraction of maximum health.")
                .defineInRange("support_health_threshold", 0.65, 0.1, 0.95);
        builder.pop();
        builder.push("npc_resources");
        MAX_MANA = builder.defineInRange("max_mana", 100.0, 10.0, 10000.0);
        MANA_REGEN_PER_SECOND = builder.defineInRange("mana_regen_per_second", 4.0, 0.0, 100.0);
        builder.pop();
        SPEC = builder.build();
    }
    private SpellPriorityConfig() {}
}