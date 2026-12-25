package com.samuel.mca_arcane_combat.client;

import com.samuel.mca_arcane_combat.network.ArcaneNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class DuelRewardScreen extends Screen {
    private EditBox search;
    private List<Item> filtered = new ArrayList<>();
    private int scroll;

    public DuelRewardScreen() {
        super(Component.translatable("mca_arcane_combat.reward.title"));
    }

    @Override
    protected void init() {
        search = new EditBox(font, width / 2 - 105, 34, 210, 18, Component.translatable("mca_arcane_combat.reward.search"));
        search.setResponder(value -> refresh());
        addRenderableWidget(search);
        refresh();
    }

    private void refresh() {
        String query = search == null ? "" : search.getValue().toLowerCase(Locale.ROOT);
        filtered = BuiltInRegistries.ITEM.stream()
                .filter(item -> item != Items.AIR)
                .filter(item -> query.isEmpty()
                        || item.getDescription().getString().toLowerCase(Locale.ROOT).contains(query)
                        || BuiltInRegistries.ITEM.getKey(item).toString().toLowerCase(Locale.ROOT).contains(query))
                .limit(2000)
                .toList();
        scroll = Math.min(scroll, Math.max(0, filtered.size() - 8));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, 14, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
        int startY = 62;
        for (int row = 0; row < 8; row++) {
            int index = scroll + row;
            if (index >= filtered.size()) break;
            Item item = filtered.get(index);
            int y = startY + row * 19;
            boolean hover = mouseX >= width / 2 - 112 && mouseX <= width / 2 + 112 && mouseY >= y && mouseY < y + 18;
            graphics.fill(width / 2 - 112, y, width / 2 + 112, y + 18, hover ? 0xAA777777 : 0x66555555);
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            graphics.drawString(font, item.getDescription(), width / 2 - 106, y + 5, 0xFFFFFF);
            graphics.drawString(font, id.toString(), width / 2 + 8, y + 5, 0xAAAAAA);
        }
        graphics.drawCenteredString(font, Component.literal((filtered.isEmpty() ? 0 : scroll + 1) + " / " + filtered.size()), width / 2, height - 18, 0xCCCCCC);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseY >= 62 && mouseY < 62 + 8 * 19) {
            int row = (int) ((mouseY - 62) / 19);
            int index = scroll + row;
            if (index >= 0 && index < filtered.size()) {
                ArcaneNetwork.claimDuelReward(BuiltInRegistries.ITEM.getKey(filtered.get(index)).toString());
                onClose();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scroll = Math.max(0, Math.min(Math.max(0, filtered.size() - 8), scroll - (int) Math.signum(delta) * 3));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
