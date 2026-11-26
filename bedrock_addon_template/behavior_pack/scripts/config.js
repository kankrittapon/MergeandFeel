// Global Configuration for Merge'n'Feel Bedrock

export const Config = {
    // --- Mob Stacking ---
    MobStacking: {
        enabled: true,
        radius: 10,
        scanInterval: 20, // Ticks (20 = 1 second)
        // Modes: "NORMAL" (peel one off), "ONE_HIT_KILL" (kill entire stack)
        mode: "NORMAL",
        maxStack: 64,
        excludeTypes: [
            "minecraft:player",
            "minecraft:villager",
            "minecraft:wandering_trader",
            "minecraft:ender_dragon",
            "minecraft:wither"
        ]
    },

    // --- Item Stacking (Placeholder for future) ---
    ItemStacking: {
        enabled: true,
        radius: 5
    }
};
