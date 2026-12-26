package com.samuel.mca_arcane_combat.client;

import com.samuel.mca_arcane_combat.menu.ResidentSpellbookMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class ResidentSpellbookScreen extends AbstractContainerScreen<ResidentSpellbookMenu> {
    public ResidentSpellbookScreen(ResidentSpellbookMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, Component.translatable("screen.mca_arcane_combat.resident_spellbook"));
        this.imageWidth = 230;
        this.imageHeight = 330;
        this.inventoryLabelY = 999;
        this.titleLabelY = 999;
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = (width - imageWidth) / 2, y = (height - imageHeight) / 2;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFF211C29);
        graphics.fill(x + 4, y + 4, x + imageWidth - 4, y + imageHeight - 4, 0xFF393044);
        graphics.fill(x + 5, y + 22, x + 225, y + 112, 0xFF2B2435);
        graphics.fill(x + 5, y + 132, x + 225, y + 218, 0xFF2B2435);
        graphics.fill(x + 5, y + 236, x + 225, y + 324, 0xFF211C29);
        graphics.drawString(font, Component.translatable("screen.mca_arcane_combat.equipment"), x + 8, y + 7, 0xFFFFFF, false);
        graphics.drawString(font, Component.translatable("screen.mca_arcane_combat.armor"), x + 27, y + 25, 0xD8D0E5, false);
        graphics.drawString(font, Component.translatable("screen.mca_arcane_combat.hands"), x + 194, y + 25, 0xD8D0E5, false);
        graphics.drawString(font, Component.translatable("screen.mca_arcane_combat.spellbook"), x + 91, y + 31, 0xD8D0E5, false);
        graphics.drawString(font, Component.translatable("screen.mca_arcane_combat.resident_inventory"), x + 8, y + 120, 0xFFFFFF, false);
        graphics.drawString(font, Component.translatable("screen.mca_arcane_combat.player_inventory"), x + 8, y + 224, 0xFFFFFF, false);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
