package com.samuel.mca_arcane_combat.client;

import net.minecraft.client.Minecraft;

public final class DuelClientHandler {
    private DuelClientHandler() {}

    public static void openRewardScreen() {
        Minecraft.getInstance().setScreen(new DuelRewardScreen());
    }
}
