package com.bokkchoy.mergefeel.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.bokkchoy.mergefeel.config.MergeConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.api.distmarker.Dist;

@Mod.EventBusSubscriber(modid = "mergefeel", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class MergeFeelHudOverlay {

    public static final int BTN_W = 124;
    public static final int BTN_H = 26;

    public static int getX(int screenW) {
        int offsetX = 10;
        switch (ClientMergeFeelState.currentCorner) {
            case TOP_RIGHT:
            case BOTTOM_RIGHT:
                return screenW - BTN_W - offsetX;
            case TOP_LEFT:
            case BOTTOM_LEFT:
            default:
                return offsetX;
        }
    }

    public static int getStackY(int screenH) {
        switch (ClientMergeFeelState.currentCorner) {
            case BOTTOM_LEFT:
            case BOTTOM_RIGHT:
                // Bottom corners: OmniCore is at screenH - 38. Totem is at screenH - 68. Stacker is at screenH - 98.
                return screenH - 98;
            case TOP_LEFT:
            case TOP_RIGHT:
            default:
                // Top corners: OmniCore is at 10..38. Stacker is at 42..68. Totem is at 72..98.
                return 42;
        }
    }

    public static int getTotemY(int screenH) {
        switch (ClientMergeFeelState.currentCorner) {
            case BOTTOM_LEFT:
            case BOTTOM_RIGHT:
                return screenH - 68;
            case TOP_LEFT:
            case TOP_RIGHT:
            default:
                return 72;
        }
    }

    public static final IGuiOverlay HUD_OVERLAY = (gui, gfx, partialTick, screenW, screenH) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        if (ClientMergeFeelState.isHudHidden) return;
        // Don't render in standard HUD overlay if a transparent cursor screen is active
        if (mc.screen instanceof MergeFeelCursorScreen) return;
        if (mc.screen != null && mc.screen.getClass().getSimpleName().equals("PvPCursorScreen")) return;

        int x = getX(screenW);
        int stackY = getStackY(screenH);
        int totemY = getTotemY(screenH);

        renderStackerCard(gfx, x, stackY, BTN_W, BTN_H, false, false);
        renderTotemCard(gfx, x, totemY, BTN_W, BTN_H, false, false);
    };

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("mergefeel_hud", HUD_OVERLAY);
    }

    public static void renderStackerCard(GuiGraphics gfx, int x, int y, int w, int h, boolean hovered, boolean cursorActive) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;

        MergeConfig.MobStackMode mode = ClientMergeFeelState.mobStackMode;

        int borderCol;
        int bgCol;
        String title;
        int titleCol;

        switch (mode) {
            case ONE_HIT_KILL:
                borderCol = hovered ? 0xFFFFAAAA : 0xFFDC2626;
                bgCol = 0xE6260808;
                title = "💥 STACK: ONE-HIT";
                titleCol = hovered ? 0xFFFFFFFF : 0xFFF87171;
                break;
            case NORMAL:
                borderCol = hovered ? 0xFFFDE047 : 0xFFD97706;
                bgCol = 0xE6241A06;
                title = "📦 STACK: NORMAL";
                titleCol = hovered ? 0xFFFFFFFF : 0xFFFCD34D;
                break;
            case OFF:
            default:
                borderCol = hovered ? 0xFF9CA3AF : 0xFF4B5563;
                bgCol = 0xE6111827;
                title = "📦 STACK: OFF";
                titleCol = hovered ? 0xFFE5E7EB : 0xFF9CA3AF;
                break;
        }

        RenderSystem.enableBlend();
        gfx.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0x99000000);
        if (hovered) {
            gfx.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xAAFFD700);
        }
        gfx.fill(x, y, x + w, y + h, borderCol);
        gfx.fill(x + 1, y + 1, x + w - 1, y + h - 1, bgCol);

        // Header Title
        gfx.drawString(font, title, x + 6, y + 4, titleCol, true);

        // Subtitle / Control Shortcut Hint
        String hint = cursorActive ? "§e[L:Mode §7| §cR:Unstack]" : "§7[Ctrl] UI [Alt+J]";
        gfx.drawString(font, hint, x + 6, y + 15, 0xFFAAAAAA, false);

        RenderSystem.disableBlend();
    }

    public static void renderTotemCard(GuiGraphics gfx, int x, int y, int w, int h, boolean hovered, boolean cursorActive) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;

        MergeConfig.AutoTotemMode mode = ClientMergeFeelState.autoTotemMode;

        int borderCol;
        int bgCol;
        String title;
        int titleCol;

        switch (mode) {
            case LOW_HP_REPLACE_SHIELD:
                borderCol = hovered ? 0xFFFCD34D : 0xFFF59E0B;
                bgCol = 0xE6241A06;
                title = "🛡️ TOTEM: RESCUE";
                titleCol = hovered ? 0xFFFFFFFF : 0xFFFCD34D;
                break;
            case FILL_WHEN_EMPTY:
                borderCol = hovered ? 0xFF6EE7B7 : 0xFF059669;
                bgCol = 0xE6051E14;
                title = "✨ TOTEM: EMPTY";
                titleCol = hovered ? 0xFFFFFFFF : 0xFF6EE7B7;
                break;
            case OFF:
            default:
                borderCol = hovered ? 0xFF9CA3AF : 0xFF4B5563;
                bgCol = 0xE6111827;
                title = "✨ TOTEM: OFF";
                titleCol = hovered ? 0xFFE5E7EB : 0xFF9CA3AF;
                break;
        }

        RenderSystem.enableBlend();
        gfx.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0x99000000);
        if (hovered) {
            gfx.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xAAFFD700);
        }
        gfx.fill(x, y, x + w, y + h, borderCol);
        gfx.fill(x + 1, y + 1, x + w - 1, y + h - 1, bgCol);

        // Header Title
        gfx.drawString(font, title, x + 6, y + 4, titleCol, true);

        // Subtitle / Control Shortcut Hint
        String hint = cursorActive ? "§e[L:Mode §7| §6R:Corner]" : "§7[Ctrl] UI [Alt+J]";
        gfx.drawString(font, hint, x + 6, y + 15, 0xFFAAAAAA, false);

        RenderSystem.disableBlend();
    }
}
