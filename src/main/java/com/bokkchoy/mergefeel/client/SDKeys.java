// sd/client/SDKeys.java
package com.bokkchoy.mergefeel.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.bokkchoy.mergefeel.net.CycleAutoTotemModeC2S;
import com.bokkchoy.mergefeel.net.CycleMobStackModeC2S;
import com.bokkchoy.mergefeel.net.MergeNet;
import com.bokkchoy.mergefeel.net.UnstackMobsC2S;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class SDKeys {

    // Default keybinds unbound to avoid clashes with JEI, Backpacks, Minimaps, etc.
    public static KeyMapping CYCLE_AUTOTOTEM_MODE;
    public static KeyMapping CYCLE_MOBSTACK_MODE;
    public static KeyMapping UNSTACK_MOBS;
    public static KeyMapping CURSOR_KEY;

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent e) {
        CYCLE_AUTOTOTEM_MODE = new KeyMapping(
                "key.mergefeel.cycle_autototem_mode",
                KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM,
                InputConstants.UNKNOWN.getValue(), // Unbound by default
                "key.categories.mergefeel"
        );
        CYCLE_MOBSTACK_MODE = new KeyMapping(
                "key.mergefeel.cycle_mobstack_mode",
                KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM,
                InputConstants.UNKNOWN.getValue(), // Unbound by default
                "key.categories.mergefeel"
        );
        UNSTACK_MOBS = new KeyMapping(
                "key.mergefeel.unstack_mobs",
                KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM,
                InputConstants.UNKNOWN.getValue(), // Unbound by default
                "key.categories.mergefeel"
        );
        CURSOR_KEY = new KeyMapping(
                "key.mergefeel.cursor_screen",
                KeyConflictContext.IN_GAME,
                KeyModifier.NONE,
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_LEFT_CONTROL,
                "key.categories.mergefeel"
        );

        e.register(CYCLE_AUTOTOTEM_MODE);
        e.register(CYCLE_MOBSTACK_MODE);
        e.register(UNSTACK_MOBS);
        e.register(CURSOR_KEY);
    }

    @Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class ClientBus {

        @SubscribeEvent
        public static void onKey(InputEvent.Key e) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;

            // Handle optional standalone keybindings if player manually bound them
            if (mc.screen == null) {
                if (CYCLE_AUTOTOTEM_MODE != null && CYCLE_AUTOTOTEM_MODE.consumeClick()) {
                    MergeNet.CH.sendToServer(new CycleAutoTotemModeC2S());
                    ClientMergeFeelState.cycleLocalAutoTotem();
                }
                if (CYCLE_MOBSTACK_MODE != null && CYCLE_MOBSTACK_MODE.consumeClick()) {
                    MergeNet.CH.sendToServer(new CycleMobStackModeC2S());
                    ClientMergeFeelState.cycleLocalMobStack();
                }
                if (UNSTACK_MOBS != null && UNSTACK_MOBS.consumeClick()) {
                    MergeNet.CH.sendToServer(new UnstackMobsC2S());
                }

                // Ctrl pressed: Open MergeFeel cursor screen if screen is null
                if (e.getAction() == GLFW.GLFW_PRESS && CURSOR_KEY.matches(e.getKey(), e.getScanCode())) {
                    mc.setScreen(new MergeFeelCursorScreen());
                }
            }
        }

        /**
         * Interoperability with OmniCore:
         * If OmniCore's PvPCursorScreen is currently open on Ctrl, render MergeFeel cards on top
         * so both mods share the screen seamlessly without overlapping!
         */
        @SubscribeEvent
        public static void onScreenRenderPost(ScreenEvent.Render.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen != null && mc.screen.getClass().getSimpleName().equals("PvPCursorScreen")) {
                int mouseX = event.getMouseX();
                int mouseY = event.getMouseY();

                boolean stackHovered = MergeFeelCursorScreen.isMouseOverStacker(mouseX, mouseY);
                boolean totemHovered = MergeFeelCursorScreen.isMouseOverTotem(mouseX, mouseY);

                MergeFeelHudOverlay.renderStackerCard(event.getGuiGraphics(), MergeFeelHudOverlay.BTN_X, MergeFeelHudOverlay.STACK_BTN_Y,
                        MergeFeelHudOverlay.BTN_W, MergeFeelHudOverlay.BTN_H, stackHovered, true);

                MergeFeelHudOverlay.renderTotemCard(event.getGuiGraphics(), MergeFeelHudOverlay.BTN_X, MergeFeelHudOverlay.TOTEM_BTN_Y,
                        MergeFeelHudOverlay.BTN_W, MergeFeelHudOverlay.BTN_H, totemHovered, true);

                if (stackHovered) {
                    List<Component> tooltip = new ArrayList<>();
                    tooltip.add(Component.literal("§6📦 Mob Stacker Control"));
                    tooltip.add(Component.literal("§7โหมดปัจจุบัน: §f" + ClientMergeFeelState.mobStackMode.name()));
                    tooltip.add(Component.literal("§8-----------------------------"));
                    tooltip.add(Component.literal("§f• §aคลิกซ้าย: §eสลับโหมด (§7OFF ➔ NORMAL ➔ ONE-HIT§e)"));
                    tooltip.add(Component.literal("§f• §cคลิกขวา: §cสลายม็อบสแตคในพื้นที่ (Unstack)"));
                    event.getGuiGraphics().renderComponentTooltip(mc.font, tooltip, mouseX, mouseY);
                } else if (totemHovered) {
                    List<Component> tooltip = new ArrayList<>();
                    tooltip.add(Component.literal("§6✨ Auto-Totem of Undying"));
                    tooltip.add(Component.literal("§7โหมดปัจจุบัน: §f" + ClientMergeFeelState.autoTotemMode.name()));
                    tooltip.add(Component.literal("§8-----------------------------"));
                    tooltip.add(Component.literal("§f• §aคลิกซ้าย: §eสลับโหมด"));
                    tooltip.add(Component.literal("  §7- OFF: ปิดระบบ"));
                    tooltip.add(Component.literal("  §7- EMPTY: เติมเมื่อมือซ้ายว่าง"));
                    tooltip.add(Component.literal("  §7- RESCUE: ดึงโทเท็มฉุกเฉินตอนจะตาย"));
                    event.getGuiGraphics().renderComponentTooltip(mc.font, tooltip, mouseX, mouseY);
                }
            }
        }

        /**
         * Interoperability with OmniCore:
         * If mouse is clicked inside MergeFeel buttons while OmniCore's PvPCursorScreen is open,
         * handle the click, play feedback sound, and cancel event.
         */
        @SubscribeEvent
        public static void onScreenMouseClicked(ScreenEvent.MouseButtonPressed.Pre event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen != null && mc.screen.getClass().getSimpleName().equals("PvPCursorScreen")) {
                double mouseX = event.getMouseX();
                double mouseY = event.getMouseY();
                int button = event.getButton();

                if (MergeFeelCursorScreen.isMouseOverStacker(mouseX, mouseY)) {
                    if (button == 0) {
                        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                        MergeNet.CH.sendToServer(new CycleMobStackModeC2S());
                        ClientMergeFeelState.cycleLocalMobStack();
                        event.setCanceled(true);
                    } else if (button == 1) {
                        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ANVIL_LAND, 1.5f));
                        MergeNet.CH.sendToServer(new UnstackMobsC2S());
                        if (mc.player != null) {
                            mc.player.displayClientMessage(Component.literal("§e[Merge'n'Feel] §fUnstacking nearby mobs..."), true);
                        }
                        event.setCanceled(true);
                    }
                } else if (MergeFeelCursorScreen.isMouseOverTotem(mouseX, mouseY)) {
                    if (button == 0 || button == 1) {
                        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                        MergeNet.CH.sendToServer(new CycleAutoTotemModeC2S());
                        ClientMergeFeelState.cycleLocalAutoTotem();
                        event.setCanceled(true);
                    }
                }
            }
        }
    }
}
