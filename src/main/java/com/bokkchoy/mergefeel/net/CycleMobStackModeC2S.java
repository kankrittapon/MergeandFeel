package com.bokkchoy.mergefeel.net;

import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import com.bokkchoy.mergefeel.mob.MobStackRuntime;

import java.util.function.Supplier;

public class CycleMobStackModeC2S {
    public CycleMobStackModeC2S() {}
    public static void encode(CycleMobStackModeC2S __unused, FriendlyByteBuf __unused2) {}
    public static CycleMobStackModeC2S decode(FriendlyByteBuf __unused) { return new CycleMobStackModeC2S(); }

    public static void handle(CycleMobStackModeC2S pkt, Supplier<NetworkEvent.Context> ctxSup) {
        var ctx = ctxSup.get();
        ServerPlayer sp = ctx.getSender();
        ctx.enqueueWork(() -> {
            if (sp != null) {
                if (!sp.hasPermissions(2)) {
                    sp.sendSystemMessage(Component.literal("§cYou do not have permission to modify server mob stacking. (Requires OP Level 2)"));
                    return;
                }
                var next = MobStackRuntime.cycle();
                Component msg;
                switch (next) {
                    case OFF -> msg = Component.literal("Mob Stack Mode: OFF").withStyle(ChatFormatting.RED);
                    case NORMAL -> msg = Component.literal("Mob Stack Mode: NORMAL").withStyle(ChatFormatting.YELLOW);
                    case ONE_HIT_KILL -> msg = Component.literal("Mob Stack Mode: ONE-HIT-KILL").withStyle(ChatFormatting.GREEN);
                    default -> msg = Component.literal("Mob Stack Mode: Unknown").withStyle(ChatFormatting.GRAY);
                }
                sp.sendSystemMessage(msg);
                MergeNet.broadcastMobMode(sp.getServer());
            }
        });
        ctx.setPacketHandled(true);
    }
}
