package com.samuel.mca_arcane_combat.client;

import com.samuel.mca_arcane_combat.menu.ResidentSpellbookMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.resources.ResourceLocation;

public class ResidentSpellbookScreen extends AbstractContainerScreen<ResidentSpellbookMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("minecraft", "textures/gui/container/generic_54.png");
    public ResidentSpellbookScreen(ResidentSpellbookMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, Component.translatable("screen.mca_arcane_combat.resident_spellbook"));
        this.imageWidth = 176;
        this.imageHeight = 172;
        this.inventoryLabelY = 999;
    }
    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = (width-imageWidth)/2, y=(height-imageHeight)/2;
        graphics.fill(x, y, x+imageWidth, y+imageHeight, 0xFF25202F);
        graphics.fill(x+4, y+4, x+imageWidth-4, y+imageHeight-4, 0xFF393044);
        graphics.fill(x+76, y+31, x+100, y+55, 0xFF17131D);
        graphics.fill(x+7, y+80, x+169, y+164, 0xFF211C29);
        graphics.drawString(font, Component.translatable("screen.mca_arcane_combat.slot_label"), x+8, y+13, 0xFFFFFF, false);
        graphics.drawString(font, Component.translatable("screen.mca_arcane_combat.inventory"), x+8, y+69, 0xFFFFFF, false);
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
