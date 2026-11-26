package com.bokkchoy.mergefeel.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

public class ItemStacker {
    private static final String SD_NBT_KEY = "sdTotal";

    // === tick รวมกองเป็นระยะ (เหมือนเดิม) ===
    @SubscribeEvent
    public void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Level level = e.level;
        if (level.isClientSide) return;

        int cooldown = com.bokkchoy.mergefeel.config.MergeConfig.MERGE_SCAN_COOLDOWN.get();
        if ((level.getGameTime() % cooldown) != 0) return;

        for (Player p : level.players()) {
            mergeAround(level, p.getX(), p.getY(), p.getZ());
        }
    }

    // Initialize total and name immediately when an item entity spawns in the world
    @SubscribeEvent
    public void onItemJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide()) return;
        if (!(e.getEntity() instanceof ItemEntity it)) return;
        if (isExcluded(it.getItem())) return;
        long total = getTotalOrInit(it);
        setTotal(it, total);
        clampVisibleStack(it, total);
        refreshItemName(it, (int) total);
    }

    private void mergeAround(Level level, double x, double y, double z) {
        double r = com.bokkchoy.mergefeel.config.MergeConfig.MERGE_RADIUS.get();
        AABB box = new AABB(x - r, y - r, z - r, x + r, y + r, z + r);
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, box, it -> !it.isRemoved());

        for (int i = 0; i < items.size(); i++) {
            ItemEntity a = items.get(i);
            if (a.isRemoved()) continue;

            ItemStack sa = a.getItem();
            if (isExcluded(sa)) continue;

            // init sdTotal ถ้ายังไม่เคยตั้ง
            long aTotal = getTotalOrInit(a);

            for (int j = i + 1; j < items.size(); j++) {
                ItemEntity b = items.get(j);
                if (b.isRemoved()) continue;

                ItemStack sb = b.getItem();
                if (isExcluded(sb)) continue;
                if (!ItemStack.isSameItemSameTags(sa, sb)) continue;

                // ดึงยอดรวมจากอีกกอง
                long bTotal = getTotalOrInit(b);
                if (bTotal <= 0) continue;

                aTotal += bTotal;
                // Preserve longer lifespan to prevent premature despawn
                a.lifespan = Math.max(a.lifespan, b.lifespan);
                b.discard();
            }

            // อัปเดต a: set stack แสดงผล ≤ maxStackSize และโชว์ชื่อ x<total>
            setTotal(a, aTotal);
            clampVisibleStack(a, aTotal);
            refreshItemName(a, (int) Math.min(aTotal, Integer.MAX_VALUE));
        }
    }

    // === intercept เก็บของ: ยัดเข้ากระเป๋าเป็นชุด ๆ ตาม sdTotal ===
    @SubscribeEvent
    public void onPickup(EntityItemPickupEvent e) {
        ItemEntity entity = e.getItem();
        Player player = e.getEntity();

        if (entity.isRemoved() || player.level().isClientSide) return;
        if (isExcluded(entity.getItem())) return;

        long total = getTotalOrInit(entity);
        if (total <= 0) return;

        // Forge จะพยายามเก็บ 1 รอบเอง เรา cancel แล้วทำเองทั้งหมด
        e.setCanceled(true);

        ItemStack base = entity.getItem().copy();
        int maxStack = Math.max(1, base.getMaxStackSize());
        base.setCount(1); // โครง item

        long left = total;
        while (left > 0) {
            int give = (int) Math.min((long) maxStack, left);
            ItemStack toInsert = base.copy();
            toInsert.setCount(give);

            // พยายามยัดเข้าช่องของผู้เล่น
            player.getInventory().add(toInsert);
            int inserted = give - toInsert.getCount();
            if (inserted <= 0) {
                // กระเป๋าเต็ม ไม่สามารถเก็บได้แม้แต่ 1 ชิ้น
                break;
            }
            left -= inserted;
            if (toInsert.getCount() > 0) {
                // ใส่ได้แค่บางส่วน กระเป๋าเต็มแล้ว
                break;
            }
        }

        if (left <= 0) {
            entity.discard();
        } else {
            // อัปเดตยอดที่เหลือ + ปรับกองให้แสดงผลตาม left
            setTotal(entity, left);
            clampVisibleStack(entity, left);
            refreshItemName(entity, (int) Math.min(left, Integer.MAX_VALUE));
        }
    }

    // ---------- helpers: total ใน NBT + ชื่อ + สี ----------
    private static long getTotalOrInit(ItemEntity it) {
        var tag = it.getPersistentData();
        if (tag.contains(SD_NBT_KEY)) {
            long v = tag.getLong(SD_NBT_KEY);
            if (v > 0) return v;
        }
        long now = it.getItem().getCount();
        tag.putLong(SD_NBT_KEY, now);
        return now;
    }

    private static void setTotal(ItemEntity it, long total) {
        it.getPersistentData().putLong(SD_NBT_KEY, Math.max(0, total));
    }

    private static void clampVisibleStack(ItemEntity it, long total) {
        ItemStack s = it.getItem().copy();
        int max = Math.max(1, s.getMaxStackSize());
        s.setCount((int) Math.min((long) max, Math.max(1L, total)));
        it.setItem(s);
    }

    private static void refreshItemName(ItemEntity self, int total) {
        if (total <= 1) {
            self.setCustomName(null);
            self.setCustomNameVisible(false);
            return;
        }
        ItemStack stack = self.getItem();
        ChatFormatting color = pickItemColor(stack);

        Component base = stack.getHoverName().copy().withStyle(s -> s.withColor(color).withItalic(false));
        Component suffix = Component.literal(" x" + total).withStyle(ChatFormatting.WHITE);

        self.setCustomName(Component.empty().append(base).append(suffix));
        self.setCustomNameVisible(true);
    }

    private static boolean isExcluded(ItemStack st) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(st.getItem());
        String key = id == null ? "" : id.toString();
        return com.bokkchoy.mergefeel.config.MergeConfig.ITEM_EXCLUDED_IDS.get().contains(key);
    }

    private static ChatFormatting pickItemColor(ItemStack st) {
        if (!com.bokkchoy.mergefeel.config.MergeConfig.ITEM_COLOR_ENABLED.get()) return ChatFormatting.WHITE;

        if (st.getItem() instanceof BlockItem) return ChatFormatting.GRAY;

        ResourceLocation id = ForgeRegistries.ITEMS.getKey(st.getItem());
        String key = id == null ? "" : id.toString();

        if (com.bokkchoy.mergefeel.config.MergeConfig.OVERRIDE_MONSTER_DROPS.get().contains(key)) return ChatFormatting.RED;
        if (com.bokkchoy.mergefeel.config.MergeConfig.OVERRIDE_ORES.get().contains(key))         return ChatFormatting.GOLD;
        if (com.bokkchoy.mergefeel.config.MergeConfig.OVERRIDE_PLANTS.get().contains(key))       return ChatFormatting.GREEN;
        if (com.bokkchoy.mergefeel.config.MergeConfig.OVERRIDE_MEATS.get().contains(key))        return ChatFormatting.GOLD;

        String n = key;
        if (n.contains("ingot") || n.contains("nugget") || n.contains("ore") || n.contains("raw_"))
            return ChatFormatting.GOLD;
        if (n.contains("seed") || n.contains("sapling") || n.contains("flower"))
            return ChatFormatting.GREEN;

        return ChatFormatting.WHITE;
    }
}