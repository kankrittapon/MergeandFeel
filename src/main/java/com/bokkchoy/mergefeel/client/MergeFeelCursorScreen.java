package com.bokkchoy.mergefeel.client;

import com.bokkchoy.mergefeel.net.CycleAutoTotemModeC2S;
import com.bokkchoy.mergefeel.net.CycleMobStackModeC2S;
import com.bokkchoy.mergefeel.net.MergeNet;
import com.bokkchoy.mergefeel.net.UnstackMobsC2S;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class MergeFeelCursorScreen extends Screen {

    public MergeFeelCursorScreen() {
        super(Component.literal("Merge'n'Feel Quick Control"));
    }

    @Override
    public boolean isPauseScreen() {
        return false; // Keep the game running in real time
    }

    @Override
    public void renderBackground(GuiGraphics gfx) {
        // Completely transparent, no black tint
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        boolean stackHovered = isMouseOverStacker(mouseX, mouseY);
        boolean totemHovered = isMouseOverTotem(mouseX, mouseY);

        MergeFeelHudOverlay.renderStackerCard(gfx, MergeFeelHudOverlay.BTN_X, MergeFeelHudOverlay.STACK_BTN_Y,
                MergeFeelHudOverlay.BTN_W, MergeFeelHudOverlay.BTN_H, stackHovered, true);

        MergeFeelHudOverlay.renderTotemCard(gfx, MergeFeelHudOverlay.BTN_X, MergeFeelHudOverlay.TOTEM_BTN_Y,
                MergeFeelHudOverlay.BTN_W, MergeFeelHudOverlay.BTN_H, totemHovered, true);

        if (stackHovered) {
            List<Component> tooltip = new ArrayList<>();
            tooltip.add(Component.literal("§6📦 Mob Stacker Control"));
            tooltip.add(Component.literal("§7โหมดปัจจุบัน: §f" + ClientMergeFeelState.mobStackMode.name()));
            tooltip.add(Component.literal("§8-----------------------------"));
            tooltip.add(Component.literal("§f• §aคลิกซ้าย: §eสลับโหมด (§7OFF ➔ NORMAL ➔ ONE-HIT§e)"));
            tooltip.add(Component.literal("§f• §cคลิกขวา: §cสลายม็อบสแตคในพื้นที่ (Unstack)"));
            gfx.renderComponentTooltip(this.font, tooltip, mouseX, mouseY);
        } else if (totemHovered) {
            List<Component> tooltip = new ArrayList<>();
            tooltip.add(Component.literal("§6✨ Auto-Totem of Undying"));
            tooltip.add(Component.literal("§7โหมดปัจจุบัน: §f" + ClientMergeFeelState.autoTotemMode.name()));
            tooltip.add(Component.literal("§8-----------------------------"));
            tooltip.add(Component.literal("§f• §aคลิกซ้าย: §eสลับโหมด"));
            tooltip.add(Component.literal("  §7- OFF: ปิดระบบ"));
            tooltip.add(Component.literal("  §7- EMPTY: เติมเมื่อมือซ้ายว่าง"));
            tooltip.add(Component.literal("  §7- RESCUE: ดึงโทเท็มฉุกเฉินตอนจะตาย"));
            gfx.renderComponentTooltip(this.font, tooltip, mouseX, mouseY);
        }

        super.render(gfx, mouseX, mouseY, partialTick);
    }

    public static boolean isMouseOverStacker(double mouseX, double mouseY) {
        return mouseX >= MergeFeelHudOverlay.BTN_X && mouseX <= MergeFeelHudOverlay.BTN_X + MergeFeelHudOverlay.BTN_W
                && mouseY >= MergeFeelHudOverlay.STACK_BTN_Y && mouseY <= MergeFeelHudOverlay.STACK_BTN_Y + MergeFeelHudOverlay.BTN_H;
    }

    public static boolean isMouseOverTotem(double mouseX, double mouseY) {
        return mouseX >= MergeFeelHudOverlay.BTN_X && mouseX <= MergeFeelHudOverlay.BTN_X + MergeFeelHudOverlay.BTN_W
                && mouseY >= MergeFeelHudOverlay.TOTEM_BTN_Y && mouseY <= MergeFeelHudOverlay.TOTEM_BTN_Y + MergeFeelHudOverlay.BTN_H;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Minecraft mc = Minecraft.getInstance();
        if (isMouseOverStacker(mouseX, mouseY)) {
            if (button == 0) { // Left-Click: Cycle Mob Stack Mode
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                MergeNet.CH.sendToServer(new CycleMobStackModeC2S());
                ClientMergeFeelState.cycleLocalMobStack();
                return true;
            } else if (button == 1) { // Right-Click: Unstack nearby mobs
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ANVIL_LAND, 1.5f));
                MergeNet.CH.sendToServer(new UnstackMobsC2S());
                if (mc.player != null) {
                    mc.player.displayClientMessage(Component.literal("§e[Merge'n'Feel] §fUnstacking nearby mobs..."), true);
                }
                return true;
            }
        } else if (isMouseOverTotem(mouseX, mouseY)) {
            if (button == 0 || button == 1) { // Left or Right Click: Cycle Totem Mode
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                MergeNet.CH.sendToServer(new CycleAutoTotemModeC2S());
                ClientMergeFeelState.cycleLocalAutoTotem();
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_LEFT_CONTROL || keyCode == GLFW.GLFW_KEY_RIGHT_CONTROL
                || SDKeys.CURSOR_KEY.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }
}
