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
        int x = MergeFeelHudOverlay.getX(this.width);
        int stackY = MergeFeelHudOverlay.getStackY(this.height);
        int totemY = MergeFeelHudOverlay.getTotemY(this.height);

        boolean stackHovered = isMouseOverStacker(mouseX, mouseY, this.width, this.height);
        boolean totemHovered = isMouseOverTotem(mouseX, mouseY, this.width, this.height);

        MergeFeelHudOverlay.renderStackerCard(gfx, x, stackY,
                MergeFeelHudOverlay.BTN_W, MergeFeelHudOverlay.BTN_H, stackHovered, true);

        MergeFeelHudOverlay.renderTotemCard(gfx, x, totemY,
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
            tooltip.add(Component.literal("§f• §aคลิกซ้าย: §eสลับโหมด Auto-Totem"));
            tooltip.add(Component.literal("  §7- OFF: ปิดระบบ"));
            tooltip.add(Component.literal("  §7- EMPTY: เติมเมื่อมือซ้ายว่าง"));
            tooltip.add(Component.literal("  §7- RESCUE: ดึงโทเท็มฉุกเฉินตอนจะตาย"));
            tooltip.add(Component.literal("§f• §eคลิกขวา: §7ย้ายมุม HUD (§6" + ClientMergeFeelState.formatCornerName(ClientMergeFeelState.currentCorner) + "§7)"));
            tooltip.add(Component.literal("§f• §bAlt+J: §7ซ่อน/แสดง HUD (§b" + (ClientMergeFeelState.isHudHidden ? "ซ่อนอยู่" : "แสดงอยู่") + "§7)"));
            gfx.renderComponentTooltip(this.font, tooltip, mouseX, mouseY);
        }

        super.render(gfx, mouseX, mouseY, partialTick);
    }

    public static boolean isMouseOverStacker(double mouseX, double mouseY, int screenW, int screenH) {
        int x = MergeFeelHudOverlay.getX(screenW);
        int y = MergeFeelHudOverlay.getStackY(screenH);
        return mouseX >= x && mouseX <= x + MergeFeelHudOverlay.BTN_W
                && mouseY >= y && mouseY <= y + MergeFeelHudOverlay.BTN_H;
    }

    public static boolean isMouseOverTotem(double mouseX, double mouseY, int screenW, int screenH) {
        int x = MergeFeelHudOverlay.getX(screenW);
        int y = MergeFeelHudOverlay.getTotemY(screenH);
        return mouseX >= x && mouseX <= x + MergeFeelHudOverlay.BTN_W
                && mouseY >= y && mouseY <= y + MergeFeelHudOverlay.BTN_H;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Minecraft mc = Minecraft.getInstance();
        if (isMouseOverStacker(mouseX, mouseY, this.width, this.height)) {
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
        } else if (isMouseOverTotem(mouseX, mouseY, this.width, this.height)) {
            if (button == 0) { // Left-Click: Cycle Totem Mode
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                MergeNet.CH.sendToServer(new CycleAutoTotemModeC2S());
                ClientMergeFeelState.cycleLocalAutoTotem();
                return true;
            } else if (button == 1) { // Right-Click: Cycle Corner!
                ClientMergeFeelState.cycleCorner(mc);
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
