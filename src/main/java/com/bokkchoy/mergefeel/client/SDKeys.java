// sd/client/SDKeys.java
package com.bokkchoy.mergefeel.client;

import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;              // <= ใช้อันนี้แทน InputConstants สำหรับปุ่ม


import com.bokkchoy.mergefeel.net.CycleAutoTotemModeC2S;
import com.bokkchoy.mergefeel.net.CycleMobStackModeC2S;

@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class SDKeys {


    public static KeyMapping CYCLE_AUTOTOTEM_MODE; // ปุ่ม B (example)
    public static KeyMapping CYCLE_MOBSTACK_MODE; // ปุ่ม H (example)
    public static KeyMapping UNSTACK_MOBS; // ปุ่ม U

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent e) {



        CYCLE_AUTOTOTEM_MODE = new KeyMapping(
                "key.stackeddrops.cycle_autototem_mode",
                GLFW.GLFW_KEY_B,                 // ปุ่ม B (change in Controls if desired)
                "key.categories.stackeddrops"
        );
        CYCLE_MOBSTACK_MODE = new KeyMapping(
                "key.stackeddrops.cycle_mobstack_mode",
                GLFW.GLFW_KEY_H,                 // ปุ่ม H
                "key.categories.stackeddrops"
        );
        UNSTACK_MOBS = new KeyMapping(
                "key.stackeddrops.unstack_mobs",
                GLFW.GLFW_KEY_U,                 // ปุ่ม U
                "key.categories.stackeddrops"
        );



        e.register(CYCLE_AUTOTOTEM_MODE);
        e.register(CYCLE_MOBSTACK_MODE);
        e.register(UNSTACK_MOBS);
    }

    @Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class ClientBus {
        @SubscribeEvent
        public static void onKey(InputEvent.Key e) {
            handleClicks();
        }

        @SubscribeEvent
        public static void onMouse(InputEvent.MouseButton e) {
            handleClicks();
        }

        private static void handleClicks() {


            if (CYCLE_AUTOTOTEM_MODE != null && CYCLE_AUTOTOTEM_MODE.consumeClick()) {
                com.bokkchoy.mergefeel.net.MergeNet.CH.sendToServer(new CycleAutoTotemModeC2S());
            }
            if (CYCLE_MOBSTACK_MODE != null && CYCLE_MOBSTACK_MODE.consumeClick()) {
                com.bokkchoy.mergefeel.net.MergeNet.CH.sendToServer(new CycleMobStackModeC2S());
            }
            if (UNSTACK_MOBS != null && UNSTACK_MOBS.consumeClick()) {
                com.bokkchoy.mergefeel.net.MergeNet.CH.sendToServer(new com.bokkchoy.mergefeel.net.UnstackMobsC2S());
            }
        }
    }
}