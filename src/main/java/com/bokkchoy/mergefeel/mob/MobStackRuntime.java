package com.bokkchoy.mergefeel.mob;

public class MobStackRuntime {
    private static volatile boolean enabled = false; // start disabled; user must enable via keybind

    private static volatile com.bokkchoy.mergefeel.config.MergeConfig.MobStackMode mode = com.bokkchoy.mergefeel.config.MergeConfig.MobStackMode.OFF;

    public static boolean isEnabled() { return enabled; }
    public static void setEnabled(boolean b) { enabled = b; }
    public static boolean toggle() { enabled = !enabled; return enabled; }

    public static com.bokkchoy.mergefeel.config.MergeConfig.MobStackMode getMode() { return mode; }
    public static void setMode(com.bokkchoy.mergefeel.config.MergeConfig.MobStackMode m) {
        mode = m;
        enabled = (m != com.bokkchoy.mergefeel.config.MergeConfig.MobStackMode.OFF);
    }
    public static com.bokkchoy.mergefeel.config.MergeConfig.MobStackMode cycle() {
        var next = switch (mode) {
            case OFF -> com.bokkchoy.mergefeel.config.MergeConfig.MobStackMode.NORMAL;
            case NORMAL -> com.bokkchoy.mergefeel.config.MergeConfig.MobStackMode.ONE_HIT_KILL;
            case ONE_HIT_KILL -> com.bokkchoy.mergefeel.config.MergeConfig.MobStackMode.OFF;
        };
        setMode(next);
        return next;
    }
}