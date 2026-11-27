package com.bokkchoy.mergefeel;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import com.bokkchoy.mergefeel.item.ItemStacker;
import com.bokkchoy.mergefeel.item.AutoTotem;
import com.bokkchoy.mergefeel.mob.MobStacker;

// Command-related imports for server-side toggles
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

@Mod(Stacks.MOD_ID)
public class Stacks {
    public static final String MOD_ID = "mergefeel";

    @SuppressWarnings("removal")
    public Stacks() {
        // โหลด/สร้างไฟล์ config (run/config/stackeddrops-common.toml)
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, com.bokkchoy.mergefeel.config.MergeConfig.COMMON_SPEC);

        // lifecycle: เรียก init เครือข่ายใน common setup
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::commonSetup);

        // Forge event bus: ลงทะเบียนระบบต่าง ๆ
        MinecraftForge.EVENT_BUS.register(new ItemStacker());
        MinecraftForge.EVENT_BUS.register(new AutoTotem());
        MinecraftForge.EVENT_BUS.register(new MobStacker());
        // SDKeys ไม่ต้อง register ที่นี่ เพราะใช้ @EventBusSubscriber ฝั่ง client อยู่แล้ว
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(com.bokkchoy.mergefeel.net.MergeNet::init);
    }

    // Register /stackmob commands on the server so players/admins can toggle/cycle without client keybinds
    @Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class CommandBus {
        @SubscribeEvent
        public static void onRegisterCommands(RegisterCommandsEvent e) {
            CommandDispatcher<CommandSourceStack> d = e.getDispatcher();
            d.register(Commands.literal("stackmob")
                    // Require permission level 2 (OP). Adjust as needed.
                    .requires(src -> src.hasPermission(2))
                    // /stackmob toggle
                    .then(Commands.literal("toggle").executes(ctx -> {
                        boolean on = com.bokkchoy.mergefeel.mob.MobStackRuntime.toggle();
                        var src = ctx.getSource();
                        src.sendSuccess(() -> Component.literal(on ? "Enabled mob stacking" : "Disabled mob stacking")
                                        .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED),
                                true);
                        if (!com.bokkchoy.mergefeel.config.MergeConfig.MOB_STACK_ENABLED.get()) {
                            src.sendSuccess(() -> Component.literal("Note: Feature disabled by server config (mobs.enabled=false)")
                                            .withStyle(ChatFormatting.YELLOW),
                                    false);
                        }
                        return 1;
                    }))
                    // /stackmob cycle
                    .then(Commands.literal("cycle").executes(ctx -> {
                        var next = com.bokkchoy.mergefeel.mob.MobStackRuntime.cycle();
                        var src = ctx.getSource();
                        Component msg = switch (next) {
                            case OFF -> Component.literal("Mob Stack Mode: OFF").withStyle(ChatFormatting.RED);
                            case NORMAL -> Component.literal("Mob Stack Mode: NORMAL").withStyle(ChatFormatting.YELLOW);
                            case ONE_HIT_KILL -> Component.literal("Mob Stack Mode: ONE-HIT-KILL").withStyle(ChatFormatting.GREEN);
                        };
                        src.sendSuccess(() -> msg, true);
                        if (!com.bokkchoy.mergefeel.config.MergeConfig.MOB_STACK_ENABLED.get()) {
                            src.sendSuccess(() -> Component.literal("Note: Feature disabled by server config (mobs.enabled=false)")
                                            .withStyle(ChatFormatting.YELLOW),
                                    false);
                        }
                        return 1;
                    }))
                    // /stackmob mode <off|normal|one_hit_kill>
                    .then(Commands.literal("mode")
                            .then(Commands.argument("value", StringArgumentType.word())
                                    .suggests((c, b) -> {
                                        b.suggest("off");
                                        b.suggest("normal");
                                        b.suggest("one_hit_kill");
                                        return b.buildFuture();
                                    })
                                    .executes(ctx -> {
                                        String v = StringArgumentType.getString(ctx, "value");
                                        var src = ctx.getSource();
                                        com.bokkchoy.mergefeel.config.MergeConfig.MobStackMode m;
                                        switch (v.toLowerCase()) {
                                            case "off" -> m = com.bokkchoy.mergefeel.config.MergeConfig.MobStackMode.OFF;
                                            case "normal" -> m = com.bokkchoy.mergefeel.config.MergeConfig.MobStackMode.NORMAL;
                                            case "one_hit_kill", "one-hit-kill", "onehitkill" -> m = com.bokkchoy.mergefeel.config.MergeConfig.MobStackMode.ONE_HIT_KILL;
                                            default -> {
                                                src.sendFailure(Component.literal("Unknown mode. Use: off | normal | one_hit_kill"));
                                                return 0;
                                            }
                                        }
                                        com.bokkchoy.mergefeel.mob.MobStackRuntime.setMode(m);
                                        Component msg = switch (m) {
                                            case OFF -> Component.literal("Mob Stack Mode set to: OFF").withStyle(ChatFormatting.RED);
                                            case NORMAL -> Component.literal("Mob Stack Mode set to: NORMAL").withStyle(ChatFormatting.YELLOW);
                                            case ONE_HIT_KILL -> Component.literal("Mob Stack Mode set to: ONE-HIT-KILL").withStyle(ChatFormatting.GREEN);
                                        };
                                        src.sendSuccess(() -> msg, true);
                                        if (!com.bokkchoy.mergefeel.config.MergeConfig.MOB_STACK_ENABLED.get()) {
                                            src.sendSuccess(() -> Component.literal("Note: Feature disabled by server config (mobs.enabled=false)")
                                                            .withStyle(ChatFormatting.YELLOW),
                                                    false);
                                        }
                                        return 1;
                                    })
                            )
                    )
                    // /stackmob status
                    .then(Commands.literal("status").executes(ctx -> {
                        var src = ctx.getSource();
                        boolean on = com.bokkchoy.mergefeel.mob.MobStackRuntime.isEnabled();
                        var mode = com.bokkchoy.mergefeel.mob.MobStackRuntime.getMode();
                        src.sendSuccess(() -> Component.literal("Mob stacking: " + (on ? "ENABLED" : "DISABLED"))
                                        .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED),
                                false);
                        src.sendSuccess(() -> Component.literal("Mode: " + mode)
                                        .withStyle(ChatFormatting.GRAY),
                                false);
                        if (!com.bokkchoy.mergefeel.config.MergeConfig.MOB_STACK_ENABLED.get()) {
                            src.sendSuccess(() -> Component.literal("Note: Feature disabled by server config (mobs.enabled=false)")
                                            .withStyle(ChatFormatting.YELLOW),
                                    false);
                        }
                        return 1;
                    }))
            );
        }

        @SubscribeEvent
        public static void onPlayerLoggedIn(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp) {
                com.bokkchoy.mergefeel.net.MergeNet.sendSyncToPlayer(sp);
            }
        }
    }
}