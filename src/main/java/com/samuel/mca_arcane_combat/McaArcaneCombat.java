package com.samuel.mca_arcane_combat;

import com.mojang.logging.LogUtils;
import com.samuel.mca_arcane_combat.magic.SpellcasterCapability;
import com.samuel.mca_arcane_combat.magic.SpellPriorityConfig;
import com.samuel.mca_arcane_combat.menu.ArcaneMenuRegistry;
import com.samuel.mca_arcane_combat.network.ArcaneNetwork;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(McaArcaneCombat.MOD_ID)
public final class McaArcaneCombat {
    public static final String MOD_ID = "mca_arcane_combat";
    public static final Logger LOGGER = LogUtils.getLogger();

    public McaArcaneCombat() {
        var modBus = FMLJavaModLoadingContext.get().getModEventBus();
        SpellcasterCapability.register(modBus);
        ArcaneMenuRegistry.MENUS.register(modBus);
        ArcaneNetwork.register();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, SpellPriorityConfig.SPEC);
        LOGGER.info("MCA Arcane Combat initialized.");
    }
}
