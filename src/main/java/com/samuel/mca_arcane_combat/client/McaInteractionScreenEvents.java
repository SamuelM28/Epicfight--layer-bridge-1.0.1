package com.samuel.mca_arcane_combat.client;

import com.samuel.mca_arcane_combat.McaArcaneCombat;
import com.samuel.mca_arcane_combat.network.ArcaneNetwork;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Adds MCA Arcane Combat actions after MCA has finished building its interaction screen.
 * Using Forge's ScreenEvent avoids depending on MCA's internal layout/method names.
 */
@Mod.EventBusSubscriber(modid = McaArcaneCombat.MOD_ID, value = Dist.CLIENT)
public final class McaInteractionScreenEvents {
    private McaInteractionScreenEvents() {}

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        if (!mcaArcane$isInteractionScreen(screen)) return;

        int residentId = mcaArcane$getResidentId(screen);
        if (residentId < 0) {
            McaArcaneCombat.LOGGER.warn("MCA interaction screen detected, but its resident entity could not be resolved.");
            return;
        }

        int y = screen.height - 30;
        event.addListener(Button.builder(
                Component.translatable("mca_arcane_combat.open_inventory"),
                button -> {
                    ArcaneNetwork.openMcaInventory(residentId);
                    screen.onClose();
                }).bounds(screen.width / 2 - 100, y, 95, 20).build());

        event.addListener(Button.builder(
                Component.translatable("mca_arcane_combat.duel"),
                button -> {
                    ArcaneNetwork.requestDuel(residentId);
                    screen.onClose();
                }).bounds(screen.width / 2 + 5, y, 95, 20).build());

        McaArcaneCombat.LOGGER.debug("Added inventory and duel buttons to MCA interaction screen for resident {}.", residentId);
    }

    private static boolean mcaArcane$isInteractionScreen(Screen screen) {
        for (Class<?> type = screen.getClass(); type != null; type = type.getSuperclass()) {
            String simpleName = type.getSimpleName();
            if ("InteractScreen".equals(simpleName)) return true;
        }
        return false;
    }

    private static int mcaArcane$getResidentId(Object screen) {
        try {
            Field villagerField = null;
            for (Class<?> type = screen.getClass(); type != null && villagerField == null; type = type.getSuperclass()) {
                try {
                    villagerField = type.getDeclaredField("villager");
                } catch (NoSuchFieldException ignored) {
                    // Continue through MCA's screen hierarchy.
                }
            }
            if (villagerField == null) return -1;
            villagerField.setAccessible(true);
            Object villager = villagerField.get(screen);
            if (villager == null) return -1;

            Method asEntity = villager.getClass().getMethod("asEntity");
            Object entity = asEntity.invoke(villager);
            return (int) entity.getClass().getMethod("getId").invoke(entity);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            McaArcaneCombat.LOGGER.warn("Could not resolve the resident attached to the MCA interaction screen.", exception);
            return -1;
        }
    }
}
