package com.bokkchoy.mergefeel.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class AutoTotem {

    private static boolean isEnabled() {
        return com.bokkchoy.mergefeel.config.MergeConfig.AUTO_TOTEM_ENABLED.get();
    }

    private static boolean isTotem(ItemStack st) {
        return !st.isEmpty() && st.getItem() == Items.TOTEM_OF_UNDYING;
    }

    private static boolean isShield(ItemStack st) {
        return !st.isEmpty() && st.getItem() instanceof ShieldItem;
    }

    private static void tryStoreInInventoryOrDrop(Player p, ItemStack stack) {
        if (stack.isEmpty()) return;
        boolean added = p.getInventory().add(stack);
        if (!added) {
            p.spawnAtLocation(stack);
        }
    }

    /**
     * ย้ายโทเท็มจาก inventory มาใส่มือซ้าย 1 ชิ้น
     * @param allowReplaceShield true = ยอมสลับกับโล่ (โล่จะย้ายกลับเข้ากระเป๋า ถ้ามีที่ว่าง)
     * @return สำเร็จหรือไม่
     */
    private static boolean moveOneTotemToOffhand(Player p, boolean allowReplaceShield) {
        ItemStack off = p.getOffhandItem();
        if (isTotem(off)) return true; // มีอยู่แล้ว

        boolean canPlace = off.isEmpty() || (allowReplaceShield && isShield(off));
        if (!canPlace) return false;

        // ถ้าต้องสลับกับโล่ ต้องมั่นใจว่าในกระเป๋ามีที่ว่างสำหรับเก็บโล่ ไม่ให้โล่ตกพื้นเด็ดขาด!
        if (!off.isEmpty()) {
            if (p.getInventory().getFreeSlot() == -1) {
                return false; // กระเป๋าเต็ม ห้ามปลดโล่
            }
        }

        var inv = p.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack st = inv.items.get(i);
            if (isTotem(st)) {
                if (!off.isEmpty()) {
                    ItemStack shieldCopy = off.copy();
                    p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                    tryStoreInInventoryOrDrop(p, shieldCopy);
                }

                ItemStack one = st.split(1);
                p.setItemInHand(InteractionHand.OFF_HAND, one);
                return true;
            }
        }
        return false;
    }

    // ===== 2.1 ดักตอนเก็บของ: ถ้าเก็บโทเท็ม และตั้งค่าให้เติมอัตโนมัติ → ใส่ offhand ถ้าเงื่อนไขผ่าน =====
    @SubscribeEvent
    public void onPickup(EntityItemPickupEvent e) {
        if (!isEnabled()) return;
        Player p = e.getEntity();
        if (p.level().isClientSide) return;

        var mode = AutoTotemRuntime.getPlayerMode(p);
        if (mode != com.bokkchoy.mergefeel.config.MergeConfig.AutoTotemMode.FILL_WHEN_EMPTY) return;

        ItemStack stack = e.getItem().getItem();
        if (!isTotem(stack)) return;

        boolean allowReplaceShield = com.bokkchoy.mergefeel.config.MergeConfig.AUTO_TOTEM_ALLOW_REPLACE_SHIELD.get();
        boolean offEmpty = p.getOffhandItem().isEmpty();
        boolean okToMove = offEmpty || (allowReplaceShield && isShield(p.getOffhandItem()));
        if (!okToMove) return;

        if (moveOneTotemToOffhand(p, allowReplaceShield)) {
            stack.shrink(1);
            if (stack.isEmpty()) {
                e.getItem().discard();
            }
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;

        Player p = e.player;
        if (p.level().isClientSide) return;
        if (!isEnabled()) return;

        var mode = AutoTotemRuntime.getPlayerMode(p);
        if (mode != com.bokkchoy.mergefeel.config.MergeConfig.AutoTotemMode.FILL_WHEN_EMPTY) return;

        ItemStack off = p.getOffhandItem();
        if (isTotem(off)) return;

        boolean allowReplaceShield = com.bokkchoy.mergefeel.config.MergeConfig.AUTO_TOTEM_ALLOW_REPLACE_SHIELD.get();
        if (!off.isEmpty() && (!allowReplaceShield || !isShield(off))) return;

        moveOneTotemToOffhand(p, allowReplaceShield);
    }

    // ===== 2.3 จัดการเมื่อ HP ต่ำ: พยายามสลับโทเท็มมา offhand เมื่อเลือดต่ำกว่าเกณฑ์ =====
    @SubscribeEvent
    public void onLowHpSwap(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (!isEnabled() || p.level().isClientSide) return;

        var mode = AutoTotemRuntime.getPlayerMode(p);
        if (mode != com.bokkchoy.mergefeel.config.MergeConfig.AutoTotemMode.FILL_WHEN_EMPTY) return;

        double threshold = com.bokkchoy.mergefeel.config.MergeConfig.AUTO_TOTEM_LOW_HP_THRESHOLD.get();
        float healthNow = p.getHealth();

        if (healthNow <= (float) threshold) {
            boolean allowReplaceShield = com.bokkchoy.mergefeel.config.MergeConfig.AUTO_TOTEM_ALLOW_REPLACE_SHIELD.get();
            moveOneTotemToOffhand(p, allowReplaceShield);
        }
    }

    // ===== 2.4 ป้องกันตายฉุกเฉิน (LOW_HP_REPLACE_SHIELD / Inventory Salvation) =====
    // ดักที่ LivingDeathEvent ตอนที่ดาเมจผ่านเกราะ บัฟ และคำนวณจริงแล้ว เพื่อไม่ผลาญโทเท็มทิ้งก่อนเวลาอันควร
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (!isEnabled() || p.level().isClientSide) return;
        if (e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return; // คำสั่ง /kill หรือตก Void

        var mode = AutoTotemRuntime.getPlayerMode(p);
        if (mode == com.bokkchoy.mergefeel.config.MergeConfig.AutoTotemMode.LOW_HP_REPLACE_SHIELD) {
            var inv = p.getInventory();
            boolean consumed = false;
            for (int i = 0; i < inv.items.size(); i++) {
                ItemStack st = inv.items.get(i);
                if (isTotem(st)) {
                    st.shrink(1);
                    if (st.isEmpty()) inv.items.set(i, ItemStack.EMPTY);
                    consumed = true;
                    break;
                }
            }
            if (consumed) {
                e.setCanceled(true);
                p.setHealth(1.0F);
                p.removeAllEffects();
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 900, 1));
                p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1));
                p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0));
                p.level().broadcastEntityEvent(p, (byte) 35);
            }
        }
    }
}
