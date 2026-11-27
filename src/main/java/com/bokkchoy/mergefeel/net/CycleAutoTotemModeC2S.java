package com.bokkchoy.mergefeel.net;

import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import com.bokkchoy.mergefeel.item.AutoTotemRuntime;

import java.util.function.Supplier;

public class CycleAutoTotemModeC2S {
    public CycleAutoTotemModeC2S() {}
    public static void encode(CycleAutoTotemModeC2S __unused, FriendlyByteBuf __unused2) {}
    public static CycleAutoTotemModeC2S decode(FriendlyByteBuf __unused) { return new CycleAutoTotemModeC2S(); }

    public static void handle(CycleAutoTotemModeC2S pkt, Supplier<NetworkEvent.Context> ctxSup) {
        var ctx = ctxSup.get();
        ServerPlayer sp = ctx.getSender();
        ctx.enqueueWork(() -> {
            if (sp != null) {
                var next = AutoTotemRuntime.cyclePlayer(sp);
                Component msg = switch (next) {
                    case OFF -> Component.literal("Auto-Totem: OFF").withStyle(ChatFormatting.RED);
                    case FILL_WHEN_EMPTY -> Component.literal("Auto-Totem: FILL WHEN EMPTY").withStyle(ChatFormatting.YELLOW);
                    case LOW_HP_REPLACE_SHIELD -> Component.literal("Auto-Totem: EMERGENCY INVENTORY USE").withStyle(ChatFormatting.GREEN);
                };
                sp.sendSystemMessage(msg);
                MergeNet.sendSyncToPlayer(sp);
            }
        });
        ctx.setPacketHandled(true);
    }
}
