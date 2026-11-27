package com.bokkchoy.mergefeel.net;

import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import com.bokkchoy.mergefeel.mob.MobStackRuntime;

import java.util.function.Supplier;

public class ToggleMobStackC2S {
    public ToggleMobStackC2S() {}
    public static void encode(ToggleMobStackC2S __unused, FriendlyByteBuf __unused2) {}
    public static ToggleMobStackC2S decode(FriendlyByteBuf __unused) { return new ToggleMobStackC2S(); }

    public static void handle(ToggleMobStackC2S pkt, Supplier<NetworkEvent.Context> ctxSup) {
        var ctx = ctxSup.get();
        ServerPlayer sp = ctx.getSender();
        ctx.enqueueWork(() -> {
            if (sp != null) {
                if (!sp.hasPermissions(2)) {
                    sp.sendSystemMessage(Component.literal("§cYou do not have permission to modify server mob stacking. (Requires OP Level 2)"));
                    return;
                }
                boolean on = MobStackRuntime.toggle();
                sp.sendSystemMessage(
                        Component.literal(on ? "Enabled server mob stacking" : "Disabled server mob stacking")
                                .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED)
                );
                MergeNet.broadcastMobMode(sp.getServer());
            }
        });
        ctx.setPacketHandled(true);
    }
}
