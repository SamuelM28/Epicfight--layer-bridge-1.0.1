package com.samuel.mca_arcane_combat;

import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

@Mod(McaArcaneCombat.MOD_ID)
public final class McaArcaneCombat {
    public static final String MOD_ID = "mca_arcane_combat";
    public static final Logger LOGGER = LogUtils.getLogger();

    public McaArcaneCombat() {
        LOGGER.info("MCA Arcane Combat initialized. Inventory-driven spell combat is being prepared.");
    }
}
