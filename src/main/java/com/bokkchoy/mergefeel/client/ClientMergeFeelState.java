package com.bokkchoy.mergefeel.client;

import com.bokkchoy.mergefeel.config.MergeConfig;

public class ClientMergeFeelState {
    public static volatile MergeConfig.MobStackMode mobStackMode = MergeConfig.MobStackMode.OFF;
    public static volatile MergeConfig.AutoTotemMode autoTotemMode = MergeConfig.AutoTotemMode.OFF;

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
