package com.samuel.mca_arcane_combat.mixin;

import com.samuel.mca_arcane_combat.network.ArcaneNetwork;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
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
    @Shadow protected int width;
    @Shadow protected int height;
    @Shadow protected abstract <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(T widget);

    @Inject(method = "setLayout", at = @At("TAIL"), remap = false)
    private void mcaArcane$addDuelButton(String layout, CallbackInfo ci) {
        if (!"main".equals(layout) || !getClass().getSimpleName().equals("InteractScreen")) return;
        int y = height - 28;
        addRenderableWidget(Button.builder(Component.translatable("mca_arcane_combat.open_inventory"), button -> {
            int entityId = mcaArcane$getResidentId();
            if (entityId >= 0) {
                ArcaneNetwork.openMcaInventory(entityId);
                closeMcaScreen();
            }
        }).bounds(width / 2 - 100, y, 95, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("mca_arcane_combat.duel"), button -> {
            int entityId = mcaArcane$getResidentId();
            if (entityId >= 0) {
                ArcaneNetwork.requestDuel(entityId);
                closeMcaScreen();
            }
        }).bounds(width / 2 + 5, y, 95, 20).build());
    }

    private int mcaArcane$getResidentId() {
        try {
            Field villagerField = getClass().getDeclaredField("villager");
            villagerField.setAccessible(true);
            Object villager = villagerField.get(this);
            Method asEntity = villager.getClass().getMethod("asEntity");
            Object entity = asEntity.invoke(villager);
            return (int) entity.getClass().getMethod("getId").invoke(entity);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return -1;
        }
    }

    private void closeMcaScreen() {
        try {
            getClass().getMethod("close").invoke(this);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Keep MCA's screen functional if its implementation changes.
        }
    }
}
