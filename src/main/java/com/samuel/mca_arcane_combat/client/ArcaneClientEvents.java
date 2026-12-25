package com.samuel.mca_arcane_combat.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.samuel.mca_arcane_combat.McaArcaneCombat;
import com.samuel.mca_arcane_combat.magic.SpellcasterCapability;
import com.samuel.mca_arcane_combat.menu.ArcaneMenuRegistry;
import com.samuel.mca_arcane_combat.menu.ResidentSpellbookScreen;
import com.samuel.mca_arcane_combat.network.ArcaneNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.ClientRegistry;
import net.minecraftforge.client.event.RegisterMenuScreensEvent;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = McaArcaneCombat.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ArcaneClientEvents {
    public static final KeyMapping OPEN_SLOT = new KeyMapping("key.mca_arcane_combat.open_slot",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.mca_arcane_combat");
    private ArcaneClientEvents() {}

    @SubscribeEvent public static void registerKeys(RegisterKeyMappingsEvent event) { event.register(OPEN_SLOT); }
    @SubscribeEvent public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ArcaneMenuRegistry.RESIDENT_SPELLBOOK.get(), ResidentSpellbookScreen::new);
    }

    @Mod.EventBusSubscriber(modid = McaArcaneCombat.MOD_ID, value = Dist.CLIENT)
    public static final class InputEvents {
        @SubscribeEvent public static void onKey(InputEvent.Key event) {
            while (OPEN_SLOT.consumeClick()) {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null || mc.level == null || mc.hitResult == null) return;
                Entity target = mc.crosshairPickEntity;
                if (target != null && SpellcasterCapability.isMcaResident(target)) ArcaneNetwork.openRequest(target.getId());
            }
        }
    }
}
