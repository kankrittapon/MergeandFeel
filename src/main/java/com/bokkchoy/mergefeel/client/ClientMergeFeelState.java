package com.bokkchoy.mergefeel.client;

import com.bokkchoy.mergefeel.config.MergeConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public class ClientMergeFeelState {
    public enum HudCorner {
        TOP_LEFT,
        TOP_RIGHT,
        BOTTOM_LEFT,
        BOTTOM_RIGHT
    }

    public static volatile MergeConfig.MobStackMode mobStackMode = MergeConfig.MobStackMode.OFF;
    public static volatile MergeConfig.AutoTotemMode autoTotemMode = MergeConfig.AutoTotemMode.OFF;

    public static volatile HudCorner currentCorner = HudCorner.TOP_LEFT;
    public static volatile boolean isHudHidden = false;

    public static void cycleCorner(Minecraft mc) {
        HudCorner next = switch (currentCorner) {
            case TOP_LEFT -> HudCorner.TOP_RIGHT;
            case TOP_RIGHT -> HudCorner.BOTTOM_RIGHT;
            case BOTTOM_RIGHT -> HudCorner.BOTTOM_LEFT;
            case BOTTOM_LEFT -> HudCorner.TOP_LEFT;
        };
        currentCorner = next;

        if (mc != null) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.25f));
            if (mc.player != null) {
                mc.player.displayClientMessage(
                    Component.literal("§e[Merge'n'Feel] §fย้ายตำแหน่ง HUD ไปที่: §6" + formatCornerName(next)),
                    true
                );
            }
        }
    }

    public static String formatCornerName(HudCorner corner) {
        return switch (corner) {
            case TOP_LEFT -> "บนซ้าย (Top-Left)";
            case TOP_RIGHT -> "บนขวา (Top-Right)";
            case BOTTOM_RIGHT -> "ล่างขวา (Bottom-Right)";
            case BOTTOM_LEFT -> "ล่างซ้าย (Bottom-Left)";
        };
    }

    public static void cycleLocalMobStack() {
        mobStackMode = switch (mobStackMode) {
            case OFF -> MergeConfig.MobStackMode.NORMAL;
            case NORMAL -> MergeConfig.MobStackMode.ONE_HIT_KILL;
            case ONE_HIT_KILL -> MergeConfig.MobStackMode.OFF;
        };
    }

    public static void cycleLocalAutoTotem() {
        autoTotemMode = switch (autoTotemMode) {
            case OFF -> MergeConfig.AutoTotemMode.FILL_WHEN_EMPTY;
            case FILL_WHEN_EMPTY -> MergeConfig.AutoTotemMode.LOW_HP_REPLACE_SHIELD;
            case LOW_HP_REPLACE_SHIELD -> MergeConfig.AutoTotemMode.OFF;
        };
    }
}
