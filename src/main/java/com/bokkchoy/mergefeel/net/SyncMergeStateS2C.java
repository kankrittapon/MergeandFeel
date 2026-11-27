package com.bokkchoy.mergefeel.net;

import com.bokkchoy.mergefeel.client.ClientMergeFeelState;
import com.bokkchoy.mergefeel.config.MergeConfig;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncMergeStateS2C {
    private final MergeConfig.MobStackMode mobMode;
    private final MergeConfig.AutoTotemMode totemMode;

    public SyncMergeStateS2C(MergeConfig.MobStackMode mobMode, MergeConfig.AutoTotemMode totemMode) {
        this.mobMode = mobMode;
        this.totemMode = totemMode;
    }

    public static void encode(SyncMergeStateS2C msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.mobMode);
        buf.writeEnum(msg.totemMode);
    }

    public static SyncMergeStateS2C decode(FriendlyByteBuf buf) {
        return new SyncMergeStateS2C(
                buf.readEnum(MergeConfig.MobStackMode.class),
                buf.readEnum(MergeConfig.AutoTotemMode.class)
        );
    }

    public static void handle(SyncMergeStateS2C msg, Supplier<NetworkEvent.Context> ctxSup) {
        var ctx = ctxSup.get();
        ctx.enqueueWork(() -> {
            ClientMergeFeelState.mobStackMode = msg.mobMode;
            ClientMergeFeelState.autoTotemMode = msg.totemMode;
        });
        ctx.setPacketHandled(true);
    }
}
