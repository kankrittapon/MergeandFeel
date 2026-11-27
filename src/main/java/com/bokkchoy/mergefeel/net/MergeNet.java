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

        // Sync mode state (Server -> Client)
        CH.messageBuilder(SyncMergeStateS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncMergeStateS2C::encode)
                .decoder(SyncMergeStateS2C::decode)
                .consumerMainThread(SyncMergeStateS2C::handle)
                .add();
    }

    public static void sendSyncToPlayer(net.minecraft.server.level.ServerPlayer sp) {
        if (sp == null) return;
        var mobMode = com.bokkchoy.mergefeel.mob.MobStackRuntime.getMode();
        var totemMode = com.bokkchoy.mergefeel.item.AutoTotemRuntime.getPlayerMode(sp);
        CH.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> sp), new SyncMergeStateS2C(mobMode, totemMode));
    }

    public static void broadcastMobMode(net.minecraft.server.MinecraftServer server) {
        if (server == null) return;
        var mobMode = com.bokkchoy.mergefeel.mob.MobStackRuntime.getMode();
        for (net.minecraft.server.level.ServerPlayer sp : server.getPlayerList().getPlayers()) {
            var totemMode = com.bokkchoy.mergefeel.item.AutoTotemRuntime.getPlayerMode(sp);
            CH.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> sp), new SyncMergeStateS2C(mobMode, totemMode));
        }
    }

    private MergeNet() {}
}