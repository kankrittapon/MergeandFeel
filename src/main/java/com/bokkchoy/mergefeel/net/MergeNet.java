package com.bokkchoy.mergefeel.net;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel; // สำคัญ: ใช้ subpackage simple
import com.bokkchoy.mergefeel.Stacks;

public final class MergeNet {
    private static final String PROTO = "1";

    public static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(Stacks.MOD_ID, "main"),
            () -> PROTO,
            PROTO::equals,
            PROTO::equals
    );

    public static void init() {
        int id = 0;

        // Toggle mob stack (Client -> Server)
        CH.messageBuilder(ToggleMobStackC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ToggleMobStackC2S::encode)
                .decoder(ToggleMobStackC2S::decode)
                .consumerMainThread(ToggleMobStackC2S::handle)
                .add();

        // Toggle auto totem (Client -> Server)
        CH.messageBuilder(ToggleAutoTotemC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ToggleAutoTotemC2S::encode)
                .decoder(ToggleAutoTotemC2S::decode)
                .consumerMainThread(ToggleAutoTotemC2S::handle)
                .add();

        // Cycle auto totem mode (Client -> Server)
        CH.messageBuilder(CycleAutoTotemModeC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CycleAutoTotemModeC2S::encode)
                .decoder(CycleAutoTotemModeC2S::decode)
                .consumerMainThread(CycleAutoTotemModeC2S::handle)
                .add();

        // Cycle mob stack mode (Client -> Server)
        CH.messageBuilder(CycleMobStackModeC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CycleMobStackModeC2S::encode)
                .decoder(CycleMobStackModeC2S::decode)
                .consumerMainThread(CycleMobStackModeC2S::handle)
                .add();

        // Unstack mobs in area (Client -> Server)
        CH.messageBuilder(UnstackMobsC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(UnstackMobsC2S::encode)
                .decoder(UnstackMobsC2S::decode)
                .consumerMainThread(UnstackMobsC2S::handle)
                .add();
    }

    private MergeNet() {}
}