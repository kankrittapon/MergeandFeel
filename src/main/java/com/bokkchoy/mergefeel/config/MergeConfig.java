package com.bokkchoy.mergefeel.config;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

public class MergeConfig {
    public static final ForgeConfigSpec COMMON_SPEC;

    // ---------- item ----------
    public static final ForgeConfigSpec.DoubleValue MERGE_RADIUS;
    public static final ForgeConfigSpec.IntValue    MERGE_SCAN_COOLDOWN;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> ITEM_EXCLUDED_IDS;

    // item colorization
    public static final ForgeConfigSpec.BooleanValue ITEM_COLOR_ENABLED;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> OVERRIDE_MONSTER_DROPS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> OVERRIDE_ORES;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> OVERRIDE_PLANTS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> OVERRIDE_MEATS;

    // ---------- mobs ----------
    public static final ForgeConfigSpec.BooleanValue MOB_STACK_ENABLED;
    public static final ForgeConfigSpec.BooleanValue MOB_STRICT_NBT;
    public static final ForgeConfigSpec.BooleanValue MOB_INCLUDE_BOSS;
    public static final ForgeConfigSpec.BooleanValue MOB_EXCLUDE_NPC;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> MOB_EXCLUDED_TYPES;
    public static final ForgeConfigSpec.EnumValue<MobStackMode> MOB_MODE;
    public static final ForgeConfigSpec.DoubleValue MOB_DAMAGE_PER_STACK;
    public static final ForgeConfigSpec.DoubleValue MOB_DAMAGE_CAP;
    public static final ForgeConfigSpec.BooleanValue MOB_XP_MULTIPLY_BY_COUNT;
    public static final ForgeConfigSpec.EnumValue<LootMode> MOB_LOOT_MODE;
    public static final ForgeConfigSpec.IntValue MOB_MODE_MIN_STACK;
    public static final ForgeConfigSpec.IntValue MOB_MODE_MAX_STACK;

    public static final ForgeConfigSpec.DoubleValue MOB_RADIUS_OVERWORLD;
    public static final ForgeConfigSpec.DoubleValue MOB_RADIUS_NETHER;
    public static final ForgeConfigSpec.DoubleValue MOB_RADIUS_END;

    public static final ForgeConfigSpec.IntValue    MOB_SCAN_COOLDOWN;

    // extra (ให้เข้ากับแพ็ค RPG และกันสไลม์แตก)
    public static final ForgeConfigSpec.BooleanValue MOB_IGNORE_ACTIVE_EFFECTS;
    public static final ForgeConfigSpec.IntValue     MOB_POST_SPAWN_GRACE_TICKS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> MOB_IGNORED_NBT_KEYS;
    public static final ForgeConfigSpec.BooleanValue AUTO_TOTEM_ENABLED;
    public static final ForgeConfigSpec.BooleanValue AUTO_TOTEM_FILL_WHEN_EMPTY;
    public static final ForgeConfigSpec.BooleanValue AUTO_TOTEM_ALLOW_REPLACE_SHIELD;
    public static final ForgeConfigSpec.DoubleValue  AUTO_TOTEM_LOW_HP_THRESHOLD;
    public static final ForgeConfigSpec.EnumValue<AutoTotemMode> AUTO_TOTEM_MODE;

    // Sheep shearing
    public static final ForgeConfigSpec.EnumValue<ShearMode> SHEEP_SHEAR_MODE;
    public static final ForgeConfigSpec.EnumValue<DurabilityMode> SHEEP_BULK_DURA_MODE;
    public static final ForgeConfigSpec.IntValue SHEEP_BULK_DURA_FIXED;

    public enum AutoTotemMode {
        OFF,
        FILL_WHEN_EMPTY,
        LOW_HP_REPLACE_SHIELD
    }
    public enum MobStackMode {
        OFF,
        NORMAL,
        ONE_HIT_KILL
    }
    public enum LootMode {
        SCALE_STACKS,
        PER_ROLL
    }
    public enum ShearMode { SINGLE, BULK }
    public enum DurabilityMode { COUNT, SQRT_COUNT, FIXED }
    @SuppressWarnings("unchecked")
    private static ForgeConfigSpec.ConfigValue<List<? extends String>> listOf(
            ForgeConfigSpec.Builder b, String key, List<String> def, String comment) {
        return b.comment(comment).defineList(key, def, o -> o instanceof String s && !s.isBlank());
    }

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        // ===== item =====
        b.push("item");
        MERGE_RADIUS = b.comment("Radius to merge items (blocks)")
                .defineInRange("mergeRadius", 10.0, 0.5, 256.0);
        MERGE_SCAN_COOLDOWN = b.comment("Ticks between item-merge scans (20t = 1s)")
                .defineInRange("scanCooldown", 6, 1, 1000);
        ITEM_EXCLUDED_IDS = listOf(b, "excludedItems",
                List.of(
                        // "minecraft:gold_nugget"
                ),
                "Registry names of items that should NEVER be merged by this mod (e.g., minecraft:gold_nugget)");
        b.pop();

        // ===== item colors =====
        b.push("itemColors");
        ITEM_COLOR_ENABLED = b.comment("Enable coloring of dropped item names by category")
                .define("enabled", true);

        OVERRIDE_MONSTER_DROPS = listOf(b, "monsterDrops",
                List.of(
                        "minecraft:rotten_flesh", "minecraft:bone", "minecraft:string",
                        "minecraft:ender_pearl", "minecraft:gunpowder", "minecraft:spider_eye"
                ),
                "Registry names considered as monster drops (colored RED)");

        OVERRIDE_ORES = listOf(b, "oresAndIngots",
                List.of(
                        "minecraft:iron_ingot", "minecraft:gold_ingot", "minecraft:copper_ingot",
                        "minecraft:diamond", "minecraft:emerald", "minecraft:netherite_scrap",
                        "minecraft:raw_iron", "minecraft:raw_gold", "minecraft:raw_copper"
                ),
                "Registry names considered as ores/ingots/gems (colored GOLD)");

        OVERRIDE_PLANTS = listOf(b, "plants",
                List.of(
                        "minecraft:wheat", "minecraft:wheat_seeds", "minecraft:carrot",
                        "minecraft:potato", "minecraft:beetroot", "minecraft:beetroot_seeds",
                        "minecraft:melon_slice", "minecraft:pumpkin_seeds", "minecraft:melon_seeds"
                ),
                "Registry names considered as plants/seeds (colored GREEN)");

        OVERRIDE_MEATS = listOf(b, "meats",
                List.of(
                        "minecraft:porkchop", "minecraft:cooked_porkchop",
                        "minecraft:beef", "minecraft:cooked_beef",
                        "minecraft:mutton", "minecraft:cooked_mutton",
                        "minecraft:chicken", "minecraft:cooked_chicken",
                        "minecraft:rabbit", "minecraft:cooked_rabbit"
                ),
                "Registry names considered as meats (colored GOLD ~ orange)");
        b.pop();

        // ===== mobs =====
        b.push("mobs");
        MOB_STACK_ENABLED  = b.define("enabled", true);
        // แนะนำ default=false เพื่อความเข้ากับม็อด RPG
        MOB_STRICT_NBT     = b.define("strictNbt", false);
        MOB_INCLUDE_BOSS   = b.define("includeBoss", false);
        MOB_EXCLUDE_NPC    = b.define("excludeNpc", true);
        MOB_EXCLUDED_TYPES = listOf(b, "excludedEntityTypes",
                List.of(
                        // Examples: add fully-qualified registry names here to never stack them
                        // "minecraft:creeper",
                        // "alexsmobs:grizzly_bear"
                ),
                "Registry names of entity types that should NEVER stack (supports modded mobs)");

        MOB_MODE = b
                .comment("Mob stacking runtime behavior: OFF (no stacking), NORMAL (peel one), ONE_HIT_KILL (kill whole stack)")
                .defineEnum("mode", MobStackMode.NORMAL);
        MOB_DAMAGE_PER_STACK = b
                .comment("Damage multiplier factor per stacked unit when a stacked mob hits a player")
                .defineInRange("damagePerStack", 1.0, 0.0, 100.0);
        MOB_DAMAGE_CAP = b
                .comment("Cap for effective damage multiplier (prevents huge stacks from one-shotting)")
                .defineInRange("damageMultiplierCap", 8.0, 0.0, 1000.0);
        MOB_XP_MULTIPLY_BY_COUNT = b
                .comment("When ONE_HIT_KILL is active, multiply XP by stack count")
                .define("xpMultiplyByCount", true);
        MOB_LOOT_MODE = b
                .comment("When ONE_HIT_KILL is active: SCALE_STACKS (fast) or PER_ROLL (accurate, slower)")
                .defineEnum("lootMode", LootMode.SCALE_STACKS);
        MOB_MODE_MIN_STACK = b
                .comment("Minimum stack size required to apply ONE_HIT_KILL and damage scaling (1 = always)")
                .defineInRange("modeMinStack", 1, 1, 1000000);
        MOB_MODE_MAX_STACK = b
                .comment("Maximum stack size to apply ONE_HIT_KILL and damage scaling (set very large to disable cap)")
                .defineInRange("modeMaxStack", 1000000, 1, 1000000);

        MOB_RADIUS_OVERWORLD = b.defineInRange("radiusOverworld", 25.0, 1.0, 256.0);
        MOB_RADIUS_NETHER    = b.defineInRange("radiusNether",    25.0, 1.0, 256.0);
        MOB_RADIUS_END       = b.defineInRange("radiusEnd",       25.0, 1.0, 256.0);

        MOB_SCAN_COOLDOWN    = b.defineInRange("scanCooldown", 20, 1, 2000);

        MOB_IGNORE_ACTIVE_EFFECTS = b
                .comment("Ignore active potion/effect differences when grouping mobs")
                .define("ignoreActiveEffects", true);

        MOB_POST_SPAWN_GRACE_TICKS = b
                .comment("Grace period after spawn where a mob won't be merged (helps RPG mods & slime splits)")
                .defineInRange("postSpawnGraceTicks", 15, 0, 200);

        MOB_IGNORED_NBT_KEYS = listOf(
                b, "ignoredNbtKeys",
                List.of(
                        "apotheosis:affix_data",
                        "apotheosis:rarity",
                        "levelz:level",
                        "champions:champion",
                        "mmocontent:class"
                ),
                "NBT keys to ignore when strictNbt=true (mod-added level/affix data etc.)");
        b.pop();
        // ===== autoTotem =====
        b.push("autoTotem");
        AUTO_TOTEM_ENABLED = b
                .comment("Enable Auto Totem features (default off at runtime; toggle with keybind)")
                .define("enabled", true);

        AUTO_TOTEM_FILL_WHEN_EMPTY = b
                .comment("If offhand is empty, pull a Totem of Undying from inventory into offhand")
                .define("fillOffhandWhenEmpty", true);

        AUTO_TOTEM_ALLOW_REPLACE_SHIELD = b
                .comment("Allow replacing SHIELD in offhand with a totem when HP is low")
                .define("allowReplaceShield", false);

        AUTO_TOTEM_LOW_HP_THRESHOLD = b
                .comment("If allowReplaceShield=true and HP <= this, swap shield -> totem")
                .defineInRange("lowHealthThreshold", 6.0, 0.5, 40.0);

        AUTO_TOTEM_MODE = b
                .comment("Auto Totem behavior mode: OFF, FILL_WHEN_EMPTY, LOW_HP_REPLACE_SHIELD")
                .defineEnum("mode", AutoTotemMode.OFF);
        b.pop();

        // ===== sheep =====
        b.push("sheep");
        SHEEP_SHEAR_MODE = b
                .comment("Sheep shearing mode: SINGLE (unstack one and shear), BULK (shear entire stack)")
                .defineEnum("shearMode", ShearMode.SINGLE);
        SHEEP_BULK_DURA_MODE = b
                .comment("Durability cost for BULK shearing: COUNT, SQRT_COUNT, or FIXED")
                .defineEnum("bulkDurabilityMode", DurabilityMode.COUNT);
        SHEEP_BULK_DURA_FIXED = b
                .comment("Fixed durability cost when bulkDurabilityMode=FIXED")
                .defineInRange("bulkDurabilityFixed", 1, 1, 1000);
        b.pop();

        COMMON_SPEC = b.build();
    }
}
