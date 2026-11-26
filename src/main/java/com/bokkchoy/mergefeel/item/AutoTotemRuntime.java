package com.bokkchoy.mergefeel.item;

import com.bokkchoy.mergefeel.config.MergeConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AutoTotemRuntime {
    private static final String NBT_PLAYER_MODE = "mfAutoTotemMode";
    private static final Map<UUID, MergeConfig.AutoTotemMode> PLAYER_MODES = new ConcurrentHashMap<>();

    private static volatile MergeConfig.AutoTotemMode defaultMode = MergeConfig.AutoTotemMode.OFF;

    public static boolean isEnabled(Player p) {
        return getPlayerMode(p) != MergeConfig.AutoTotemMode.OFF;
    }

    public static MergeConfig.AutoTotemMode getPlayerMode(Player p) {
        if (p == null) return defaultMode;
        return PLAYER_MODES.computeIfAbsent(p.getUUID(), u -> {
            CompoundTag pd = p.getPersistentData();
            if (pd.contains(NBT_PLAYER_MODE)) {
                try {
                    return MergeConfig.AutoTotemMode.valueOf(pd.getString(NBT_PLAYER_MODE));
                } catch (Exception ignored) {}
            }
            return MergeConfig.AUTO_TOTEM_MODE.get();
        });
    }

    public static void setPlayerMode(Player p, MergeConfig.AutoTotemMode mode) {
        if (p == null) return;
        PLAYER_MODES.put(p.getUUID(), mode);
        p.getPersistentData().putString(NBT_PLAYER_MODE, mode.name());
    }

    public static MergeConfig.AutoTotemMode cyclePlayer(Player p) {
        var cur = getPlayerMode(p);
        var next = switch (cur) {
            case OFF -> MergeConfig.AutoTotemMode.FILL_WHEN_EMPTY;
            case FILL_WHEN_EMPTY -> MergeConfig.AutoTotemMode.LOW_HP_REPLACE_SHIELD;
            case LOW_HP_REPLACE_SHIELD -> MergeConfig.AutoTotemMode.OFF;
        };
        setPlayerMode(p, next);
        return next;
    }

    // Static fallback methods for backward compatibility
    public static boolean isEnabled() { return defaultMode != MergeConfig.AutoTotemMode.OFF; }
    public static MergeConfig.AutoTotemMode getMode() { return defaultMode; }
    public static void setMode(MergeConfig.AutoTotemMode m) { defaultMode = m; }
}
