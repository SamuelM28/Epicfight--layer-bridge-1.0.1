package com.samuel.mca_arcane_combat.mixin;

import com.samuel.mca_arcane_combat.network.ArcaneNetwork;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

@Pseudo
@Mixin(targets = {
        "forge.net.conczin.mca.client.gui.AbstractDynamicScreen",
        "net.conczin.mca.client.gui.AbstractDynamicScreen",
        "net.mca.client.gui.AbstractDynamicScreen"
}, remap = false)
public abstract class McaDuelMenuMixin {
    @Inject(method = "setLayout", at = @At("TAIL"), remap = false)
    private void mcaArcane$addDuelButtons(String layout, CallbackInfo ci) {
        // MCA 7.7.6's InteractScreen uses the "interact" layout, not "main".
        if (!"interact".equals(layout) || !getClass().getSimpleName().equals("InteractScreen")) return;

        Screen screen = (Screen) (Object) this;
        int y = screen.height - 30;
        mcaArcane$addWidget(Button.builder(Component.translatable("mca_arcane_combat.open_inventory"), button -> {
            int entityId = mcaArcane$getResidentId();
            if (entityId >= 0) {
                ArcaneNetwork.openMcaInventory(entityId);
                screen.onClose();
            }
        }).bounds(screen.width / 2 - 100, y, 95, 20).build());

        mcaArcane$addWidget(Button.builder(Component.translatable("mca_arcane_combat.duel"), button -> {
            int entityId = mcaArcane$getResidentId();
            if (entityId >= 0) {
                ArcaneNetwork.requestDuel(entityId);
                screen.onClose();
            }
        }).bounds(screen.width / 2 + 5, y, 95, 20).build());
    }

    @Invoker(value = "addRenderableWidget", remap = true)
    protected abstract <T extends net.minecraft.client.gui.components.events.GuiEventListener & net.minecraft.client.gui.components.Renderable & net.minecraft.client.gui.components.narration.NarratableEntry> T mcaArcane$invokeAddRenderableWidget(T widget);

    private void mcaArcane$addWidget(AbstractWidget widget) {
        // Use Screen's inherited API directly; reflective lookup fails in some Forge/MCA remapping stages.
        try {
            mcaArcane$invokeAddRenderableWidget(widget);
        } catch (RuntimeException exception) {
            com.samuel.mca_arcane_combat.McaArcaneCombat.LOGGER.warn(
                    "Could not add an MCA Arcane Combat interaction button; the chat command remains available.", exception);
        }
    }

    private int mcaArcane$getResidentId() {
        try {
            Field villagerField = null;
            for (Class<?> type = getClass(); type != null && villagerField == null; type = type.getSuperclass()) {
                try {
                    villagerField = type.getDeclaredField("villager");
                } catch (NoSuchFieldException ignored) { }
            }
            if (villagerField == null) return -1;
            villagerField.setAccessible(true);
            Object villager = villagerField.get(this);
            Method asEntity = villager.getClass().getMethod("asEntity");
            Object entity = asEntity.invoke(villager);
            return (int) entity.getClass().getMethod("getId").invoke(entity);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return -1;
        }
    }
}
