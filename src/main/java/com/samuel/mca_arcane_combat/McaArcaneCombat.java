package com.samuel.mca_arcane_combat;

import com.mojang.logging.LogUtils;
import com.samuel.mca_arcane_combat.magic.SpellcasterCapability;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(McaArcaneCombat.MOD_ID)
public final class McaArcaneCombat {
    public static final String MOD_ID = "mca_arcane_combat";
    public static final Logger LOGGER = LogUtils.getLogger();

    public McaArcaneCombat() {
        SpellcasterCapability.register(FMLJavaModLoadingContext.get().getModEventBus());
        LOGGER.info("MCA Arcane Combat loaded: inventory-driven Iron's spellcasting enabled for MCA guards.");
    }
}
