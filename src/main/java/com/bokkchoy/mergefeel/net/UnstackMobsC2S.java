package com.bokkchoy.mergefeel.net;

import com.bokkchoy.mergefeel.mob.MobStacker;
import com.bokkchoy.mergefeel.config.MergeConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class UnstackMobsC2S {
    public UnstackMobsC2S() {}
    public static void encode(UnstackMobsC2S __unused, FriendlyByteBuf __unused2) {}
    public static UnstackMobsC2S decode(FriendlyByteBuf __unused) { return new UnstackMobsC2S(); }

    public static void handle(UnstackMobsC2S pkt, Supplier<NetworkEvent.Context> ctxSup) {
        var ctx = ctxSup.get();
        ServerPlayer sp = ctx.getSender();
        ctx.enqueueWork(() -> {
            if (sp == null) return;
            if (!sp.hasPermissions(2)) {
                sp.sendSystemMessage(Component.literal("§cYou do not have permission to unstack mobs. (Requires OP Level 2)"));
                return;
            }

            Level level = sp.level();

            double r = switch (level.dimension().location().toString()) {
                case "minecraft:the_nether" -> MergeConfig.MOB_RADIUS_NETHER.get();
                case "minecraft:the_end" -> MergeConfig.MOB_RADIUS_END.get();
                default -> MergeConfig.MOB_RADIUS_OVERWORLD.get();
            };
            r = Math.max(0.5, Math.min(r, 32.0)); // Cap radius to prevent massive lag sweeps

            AABB box = new AABB(
                    sp.getX() - r, sp.getY() - r, sp.getZ() - r,
                    sp.getX() + r, sp.getY() + r, sp.getZ() + r
            );

            int splits = MobStacker.unstackAllInArea(level, box, sp);
            if (splits > 0) {
                sp.sendSystemMessage(Component.literal("Unstacked mobs: " + splits).withStyle(ChatFormatting.GREEN));
            } else {
                sp.sendSystemMessage(Component.literal("No stacked mobs to unstack in range").withStyle(ChatFormatting.YELLOW));
            }
        });
        ctx.setPacketHandled(true);
    }
}
