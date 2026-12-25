package com.samuel.mca_arcane_combat.menu;

import com.samuel.mca_arcane_combat.McaArcaneCombat;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ArcaneMenuRegistry {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, McaArcaneCombat.MOD_ID);
    public static final RegistryObject<MenuType<ResidentSpellbookMenu>> RESIDENT_SPELLBOOK =
            MENUS.register("resident_spellbook", () -> IForgeMenuType.create(ResidentSpellbookMenu::new));
    private ArcaneMenuRegistry() {}
}
