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
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class SDKeys {

    public static KeyMapping CURSOR_KEY;
    public static KeyMapping TOGGLE_HUD_KEY;

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent e) {
        CURSOR_KEY = new KeyMapping(
                "key.mergefeel.cursor_screen",
                KeyConflictContext.IN_GAME,
                KeyModifier.NONE,
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_LEFT_CONTROL,
                "key.categories.mergefeel"
        );

        TOGGLE_HUD_KEY = new KeyMapping(
                "key.mergefeel.toggle_hud",
                KeyConflictContext.IN_GAME,
                KeyModifier.ALT,
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_J,
                "key.categories.mergefeel"
        );

        e.register(CURSOR_KEY);
        e.register(TOGGLE_HUD_KEY);
    }

    @Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class ClientBus {

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null) return;

            while (TOGGLE_HUD_KEY.consumeClick()) {
                ClientMergeFeelState.isHudHidden = !ClientMergeFeelState.isHudHidden;
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                mc.player.displayClientMessage(
                    Component.literal("§e[Merge'n'Feel] §fHUD: " + (ClientMergeFeelState.isHudHidden ? "§c[ซ่อน / Hidden]" : "§a[แสดง / Visible]")),
                    true
                );
            }
        }

        @SubscribeEvent
        public static void onKey(InputEvent.Key e) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;

            // Alt+J: Toggle HUD
            if (mc.screen == null) {
                while (TOGGLE_HUD_KEY.consumeClick()) {
                    ClientMergeFeelState.isHudHidden = !ClientMergeFeelState.isHudHidden;
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                    mc.player.displayClientMessage(
                        Component.literal("§e[Merge'n'Feel] §fHUD: " + (ClientMergeFeelState.isHudHidden ? "§c[ซ่อน / Hidden]" : "§a[แสดง / Visible]")),
                        true
                    );
                }
            }

            // Ctrl pressed: Open MergeFeel cursor screen if screen is null
            if (mc.screen == null && e.getAction() == GLFW.GLFW_PRESS && (e.getKey() == GLFW.GLFW_KEY_LEFT_CONTROL || e.getKey() == GLFW.GLFW_KEY_RIGHT_CONTROL || CURSOR_KEY.matches(e.getKey(), e.getScanCode()))) {
                if (net.minecraftforge.fml.ModList.get().isLoaded("omnicore")) {
                    return; // Let OmniCore open PvPCursorScreen as unified master screen
                }
                mc.setScreen(new MergeFeelCursorScreen());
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
                int screenW = mc.getWindow().getGuiScaledWidth();
                int screenH = mc.getWindow().getGuiScaledHeight();
                int mouseX = event.getMouseX();
                int mouseY = event.getMouseY();

                int x = MergeFeelHudOverlay.getX(screenW);
                int stackY = MergeFeelHudOverlay.getStackY(screenH);
                int totemY = MergeFeelHudOverlay.getTotemY(screenH);

                boolean stackHovered = MergeFeelCursorScreen.isMouseOverStacker(mouseX, mouseY, screenW, screenH);
                boolean totemHovered = MergeFeelCursorScreen.isMouseOverTotem(mouseX, mouseY, screenW, screenH);

                MergeFeelHudOverlay.renderStackerCard(event.getGuiGraphics(), x, stackY,
                        MergeFeelHudOverlay.BTN_W, MergeFeelHudOverlay.BTN_H, stackHovered, true);

                MergeFeelHudOverlay.renderTotemCard(event.getGuiGraphics(), x, totemY,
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
                    tooltip.add(Component.literal("§f• §aคลิกซ้าย: §eสลับโหมด Auto-Totem"));
                    tooltip.add(Component.literal("  §7- OFF: ปิดระบบ"));
                    tooltip.add(Component.literal("  §7- EMPTY: เติมเมื่อมือซ้ายว่าง"));
                    tooltip.add(Component.literal("  §7- RESCUE: ดึงโทเท็มฉุกเฉินตอนจะตาย"));
                    tooltip.add(Component.literal("§f• §eคลิกขวา: §7ย้ายมุม HUD (§6" + ClientMergeFeelState.formatCornerName(ClientMergeFeelState.currentCorner) + "§7)"));
                    tooltip.add(Component.literal("§f• §bAlt+J: §7ซ่อน/แสดง HUD (§b" + (ClientMergeFeelState.isHudHidden ? "ซ่อนอยู่" : "แสดงอยู่") + "§7)"));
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
                int screenW = mc.getWindow().getGuiScaledWidth();
                int screenH = mc.getWindow().getGuiScaledHeight();
                double mouseX = event.getMouseX();
                double mouseY = event.getMouseY();
                int button = event.getButton();

                if (MergeFeelCursorScreen.isMouseOverStacker(mouseX, mouseY, screenW, screenH)) {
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
                } else if (MergeFeelCursorScreen.isMouseOverTotem(mouseX, mouseY, screenW, screenH)) {
                    if (button == 0) {
                        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                        MergeNet.CH.sendToServer(new CycleAutoTotemModeC2S());
                        ClientMergeFeelState.cycleLocalAutoTotem();
                        event.setCanceled(true);
                    } else if (button == 1) {
                        ClientMergeFeelState.cycleCorner(mc);
                        event.setCanceled(true);
                    }
                }
            }
        }
    }
}
