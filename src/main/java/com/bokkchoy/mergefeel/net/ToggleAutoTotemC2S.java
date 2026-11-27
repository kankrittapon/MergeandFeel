package com.bokkchoy.mergefeel.net;

import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import com.bokkchoy.mergefeel.item.AutoTotemRuntime;
import com.bokkchoy.mergefeel.config.MergeConfig;

import java.util.function.Supplier;

public class ToggleAutoTotemC2S {
    public ToggleAutoTotemC2S() {}
    public static void encode(ToggleAutoTotemC2S __unused, FriendlyByteBuf __unused2) {}
    public static ToggleAutoTotemC2S decode(FriendlyByteBuf __unused) { return new ToggleAutoTotemC2S(); }

    public static void handle(ToggleAutoTotemC2S pkt, Supplier<NetworkEvent.Context> ctxSup) {
        var ctx = ctxSup.get();
        ServerPlayer sp = ctx.getSender();
        ctx.enqueueWork(() -> {
            if (sp != null) {
                var cur = AutoTotemRuntime.getPlayerMode(sp);
                var next = (cur == MergeConfig.AutoTotemMode.OFF) ? MergeConfig.AutoTotemMode.FILL_WHEN_EMPTY : MergeConfig.AutoTotemMode.OFF;
                AutoTotemRuntime.setPlayerMode(sp, next);
                boolean on = (next != MergeConfig.AutoTotemMode.OFF);
                sp.sendSystemMessage(
                        Component.literal(on ? "Auto-Totem: ENABLED (FILL_WHEN_EMPTY)" : "Auto-Totem: DISABLED")
                                .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED)
                );
                MergeNet.sendSyncToPlayer(sp);
            }
        });
        ctx.setPacketHandled(true);
    }
}
