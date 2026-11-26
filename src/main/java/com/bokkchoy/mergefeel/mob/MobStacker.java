package com.bokkchoy.mergefeel.mob;

import net.minecraft.nbt.CompoundTag;

import net.minecraft.network.chat.Component;

import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.entity.AgeableMob;

import net.minecraft.world.entity.EntityType;

import net.minecraft.world.entity.ExperienceOrb;

import net.minecraft.world.entity.Mob;

import net.minecraft.world.entity.animal.Animal;

import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.sounds.SoundSource;

import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

import net.minecraft.world.entity.boss.wither.WitherBoss;

import net.minecraft.world.entity.monster.Slime;

import net.minecraft.world.entity.monster.Zombie;

import net.minecraft.world.entity.npc.Villager;

import net.minecraft.world.entity.npc.WanderingTrader;

import net.minecraft.world.entity.player.Player;

import net.minecraft.world.item.ItemStack;

import net.minecraft.world.InteractionHand;

import net.minecraft.world.InteractionResult;

import net.minecraft.world.level.Level;

import net.minecraft.world.level.storage.loot.LootParams;

import net.minecraft.world.level.storage.loot.LootTable;

import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import net.minecraft.tags.DamageTypeTags;

import net.minecraft.world.phys.AABB;

import net.minecraftforge.event.TickEvent;

import net.minecraftforge.event.entity.living.LivingDeathEvent;

import net.minecraftforge.event.entity.living.LivingHurtEvent;

import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.event.level.ExplosionEvent;


import java.util.List;



public class MobStacker {

    private static final String NBT_KEY = "sdMobCount";

    private static final String NBT_INVULN_UNTIL = "sdUninvulnAt";

    private static final String NBT_BASE_NAME = "sdBaseNameJson";

    private static final String NBT_NO_MERGE_UNTIL = "sdNoMergeUntil";
    private static final String NBT_EXPLODE_HANDLED = "sdExplodeHandled";
    private static final String NBT_SHEEP_COLOR = "sdSheepColor";



    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onMobHurt(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof Mob m)) return;
        Level level = m.level();
        if (level.isClientSide) return;

        // ปลดสถานะอมตะทันทีถ้าหมดเวลา
        maybeReleaseInvuln(m, level);

        // ถ้าครีปเปอร์ตัวนี้กำลังระเบิดและถูกจัดการไปแล้วใน ExplosionEvent ปล่อยให้รับดาเมจตามปกติ ห้ามแยกร่างหรือยกเลิกการตาย
        if (m.getPersistentData().getBoolean(NBT_EXPLODE_HANDLED)) {
            return;
        }

        int count = getCount(m);

        if (count <= 1) return;



        float health = m.getHealth();

        float dmg = e.getAmount();

        // In ONE_HIT_KILL mode, do not intercept lethal damage here; let death event handle full-stack kill
        if (com.bokkchoy.mergefeel.mob.MobStackRuntime.getMode() == com.bokkchoy.mergefeel.config.MergeConfig.MobStackMode.ONE_HIT_KILL) {
            int cnt = getCount(m);
            int min = com.bokkchoy.mergefeel.config.MergeConfig.MOB_MODE_MIN_STACK.get();
            int max = com.bokkchoy.mergefeel.config.MergeConfig.MOB_MODE_MAX_STACK.get();
            if (cnt >= min && cnt <= max) {
                return; // allow death to proceed; onMobDeath will process entire stack
            }
        }





        if (dmg >= health) {

            e.setCanceled(true);

            setCount(m, count - 1);

            refreshName(m, count - 1);

            m.setHealth(m.getMaxHealth());

            if (e.getSource().is(DamageTypeTags.IS_FIRE) || m.isOnFire()) {

                m.clearFire();

            }



            if (level instanceof ServerLevel sl) {

                try {

                    LootTable table = sl.getServer().getLootData().getLootTable(m.getLootTable());

                    LootParams.Builder builder = new LootParams.Builder(sl)

                            .withParameter(LootContextParams.THIS_ENTITY, m)

                            .withParameter(LootContextParams.ORIGIN, m.position())

                            .withParameter(LootContextParams.DAMAGE_SOURCE, e.getSource());





                    for (ItemStack it : table.getRandomItems(builder.create(LootContextParamSets.ENTITY))) {

                        if (!it.isEmpty()) m.spawnAtLocation(it);

                    }

                    int xp = m.getExperienceReward();

                    if (xp > 0) {

                        ExperienceOrb.award(sl, m.position(), xp);

                    }

                } catch (Exception ignore) {}

            }

            m.setInvulnerable(true);

            m.getPersistentData().putLong("sdUninvulnAt", level.getGameTime() + 10);

        }

    }



    @SubscribeEvent
    public void onPlayerDamaged(net.minecraftforge.event.entity.living.LivingHurtEvent e) {
        if (!(e.getEntity() instanceof Player)) return;
        var src = e.getSource().getEntity();
        if (!(src instanceof Mob m)) return;
        int count = getCount(m);
        if (count <= 1) return;
        int min = com.bokkchoy.mergefeel.config.MergeConfig.MOB_MODE_MIN_STACK.get();
        int max = com.bokkchoy.mergefeel.config.MergeConfig.MOB_MODE_MAX_STACK.get();
        if (count < min || count > max) return;
        double per = com.bokkchoy.mergefeel.config.MergeConfig.MOB_DAMAGE_PER_STACK.get();
        double cap = com.bokkchoy.mergefeel.config.MergeConfig.MOB_DAMAGE_CAP.get();
        double mult = Math.min(count * per, cap);
        if (mult > 1.0) {
            e.setAmount((float)(e.getAmount() * mult));
        }
    }

    @SubscribeEvent
    public void onLivingTick(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent e) {
        if (e.getEntity() instanceof Mob m && !m.level().isClientSide) {
            maybeReleaseInvuln(m, m.level());
        }
    }

    @SubscribeEvent

    public void onLevelTick(TickEvent.LevelTickEvent e) {

        if (e.phase != TickEvent.Phase.END) return;

        Level level = e.level;

        if (level.isClientSide) return;

        if (!com.bokkchoy.mergefeel.config.MergeConfig.MOB_STACK_ENABLED.get()) return;

        if (!MobStackRuntime.isEnabled()) return;



        int cd = Math.max(1, com.bokkchoy.mergefeel.config.MergeConfig.MOB_SCAN_COOLDOWN.get());

        if ((level.getGameTime() % cd) != 0) return;



        double r = switch (level.dimension().location().toString()) {

            case "minecraft:the_nether" -> com.bokkchoy.mergefeel.config.MergeConfig.MOB_RADIUS_NETHER.get();

            case "minecraft:the_end" -> com.bokkchoy.mergefeel.config.MergeConfig.MOB_RADIUS_END.get();

            default -> com.bokkchoy.mergefeel.config.MergeConfig.MOB_RADIUS_OVERWORLD.get();

        };

        r = Math.max(0.5, r);



        long now = level.getGameTime();

        for (Player p : level.players()) {

            AABB sweep = new AABB(p.getX() - r, p.getY() - r, p.getZ() - r,

                    p.getX() + r, p.getY() + r, p.getZ() + r);



            List<Mob> invulns = level.getEntitiesOfClass(

                    Mob.class,

                    sweep,

                    m -> m.isInvulnerable() && m.getPersistentData().getLong(NBT_INVULN_UNTIL) > 0

            );



            for (Mob mm : invulns) {

                long until = mm.getPersistentData().getLong(NBT_INVULN_UNTIL);

                if (now >= until) {

                    mm.setInvulnerable(false);

                    mm.getPersistentData().remove(NBT_INVULN_UNTIL);

                }

            }

        }

        for (Player p : level.players()) {

            AABB box = new AABB(p.getX() - r, p.getY() - r, p.getZ() - r,

                    p.getX() + r, p.getY() + r, p.getZ() + r);

            List<Mob> mobs = level.getEntitiesOfClass(Mob.class, box, MobStacker::canParticipate);

            mergeGroup(level, mobs, r);

        }

    }

    @SubscribeEvent
    public void onExplosionDetonate(ExplosionEvent.Detonate e) {
        var exploder = e.getExplosion().getExploder();
        if (!(exploder instanceof Creeper c)) return;
        Level level = e.getLevel();
        if (level.isClientSide) return;
        int count = getCount(c);
        if (count <= 1) return;

        // ONE_HIT_KILL: scale explosion by stack size and let the entire stack disappear (no replacement)
        if (com.bokkchoy.mergefeel.mob.MobStackRuntime.getMode() == com.bokkchoy.mergefeel.config.MergeConfig.MobStackMode.ONE_HIT_KILL) {
            int min = com.bokkchoy.mergefeel.config.MergeConfig.MOB_MODE_MIN_STACK.get();
            int max = com.bokkchoy.mergefeel.config.MergeConfig.MOB_MODE_MAX_STACK.get();
            if (count >= min && count <= max) {
                float base = c.isPowered() ? 6.0F : 3.0F;
                float radius = Math.min(base * count, 30.0F);
                // Prevent default explosion effects
                e.getAffectedBlocks().clear();
                e.getAffectedEntities().clear();
                if (level instanceof ServerLevel sl) {
                    var aabb = new AABB(c.getX() - radius, c.getY() - radius, c.getZ() - radius, c.getX() + radius, c.getY() + radius, c.getZ() + radius);
                    var victims = sl.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, aabb, ent -> ent.isAlive());
                    float damage = Math.min(base * count, 40.0F);
                    for (var v : victims) {
                        if (v == c) continue;
                        double dx = v.getX() - c.getX();
                        double dy = v.getY() - c.getY();
                        double dz = v.getZ() - c.getZ();
                        double dist = Math.sqrt(dx*dx + dy*dy + dz*dz);
                        if (dist <= radius) {
                            v.hurt(sl.damageSources().explosion(e.getExplosion()), damage);
                        }
                    }
                }
                // Remove entire stack
                c.discard();
                return;
            }
        }

        // Mark handled so death handler doesn't double-peel
        c.getPersistentData().putBoolean(NBT_EXPLODE_HANDLED, true);

        Mob clone = createClonedMob(c);
        if (clone == null) return;
        clone.moveTo(c.getX(), c.getY(), c.getZ(), c.getYRot(), c.getXRot());
        setCount(clone, count - 1);
        refreshName(clone, count - 1);
        clone.setInvulnerable(true);
        clone.getPersistentData().putLong(NBT_INVULN_UNTIL, level.getGameTime() + 15);
        // Avoid immediate re-merge
        long until = level.getGameTime() + 60;
        clone.getPersistentData().putLong(NBT_NO_MERGE_UNTIL, until);
        level.addFreshEntity(clone);
    }



    private static Mob createClonedMob(Mob m) {

        @SuppressWarnings("unchecked")

        EntityType<? extends Mob> type = (EntityType<? extends Mob>) m.getType();

        Mob clone = type.create(m.level());

        if (clone == null) return null;

        CompoundTag data = new CompoundTag();

        m.saveWithoutId(data);

// Ensure the clone gets a fresh UUID; otherwise addFreshEntity will discard it as a duplicate

        data.remove("UUID");

        data.remove("UUIDMost");

        data.remove("UUIDLeast");

        data.remove("DeathTime");

        data.remove("HurtTime");

        data.remove("HurtBy");

        data.remove("HurtByTimestamp");

        data.remove("Health");

        data.remove("InLove");

        data.remove("LoveCause");

        // Clear creeper explosion/fuse flags to prevent chain deaths on cloned stack entities
        if (clone instanceof Creeper) {
            data.remove("ignited");
            data.remove("Fuse");
            data.remove("ExplosionRadius");
            data.remove("Swell");
        }
        clone.load(data);

        clone.setHealth(clone.getMaxHealth());

        return clone;

    }



    @SubscribeEvent

    public void onEntityInteract(PlayerInteractEvent.EntityInteract e) {

        if (e.getLevel().isClientSide) return;

        if (e.getHand() != InteractionHand.MAIN_HAND) return;

        // Shearing for stacked sheep
        if (e.getTarget() instanceof Sheep sheep) {
            Player player = (Player) e.getEntity();
            ItemStack held = player.getItemInHand(e.getHand());
            if (held.getItem() instanceof ShearsItem && sheep.readyForShearing()) {
                var mode = com.bokkchoy.mergefeel.config.MergeConfig.SHEEP_SHEAR_MODE.get();
                if (mode == com.bokkchoy.mergefeel.config.MergeConfig.ShearMode.SINGLE) {
                    int cnt = getCount(sheep);
                    if (cnt > 1) {
                        // Cancel vanilla, split one, shear the split sheep, and damage shears once
                        e.setCanceled(true);
                        e.setCancellationResult(InteractionResult.SUCCESS);
                        Mob split = unstackOutOne(sheep, player);
                        if (split instanceof Sheep splitSheep) {
                            splitSheep.shear(SoundSource.PLAYERS);
                        }
                        held.hurtAndBreak(1, player, pl -> pl.broadcastBreakEvent(e.getHand()));
                        return;
                    }
                    // cnt == 1: actively shear the last single sheep ourselves
                    e.setCanceled(true);
                    e.setCancellationResult(InteractionResult.SUCCESS);
                    sheep.shear(SoundSource.PLAYERS);
                    held.hurtAndBreak(1, player, pl -> pl.broadcastBreakEvent(e.getHand()));
                    return;
                } else {
                    // BULK: cancel vanilla, drop scaled wool, damage shears
                    e.setCanceled(true);
                    e.setCancellationResult(InteractionResult.SUCCESS);
                    int count = getCount(sheep);
                    int maxShear = Math.min(count, 32); // จำกัดการตัดขนแกะไม่เกิน 32 ตัวต่อครั้ง ป้องกันเซิร์ฟเวอร์กระตุก
                    int total = 0;
                    var rand = player.getRandom();
                    for (int i = 0; i < maxShear; i++) {
                        total += 1 + rand.nextInt(3); // vanilla 1..3 per sheep
                    }
                    Item woolItem = switch (sheep.getColor()) {
                        case WHITE -> Blocks.WHITE_WOOL.asItem();
                        case ORANGE -> Blocks.ORANGE_WOOL.asItem();
                        case MAGENTA -> Blocks.MAGENTA_WOOL.asItem();
                        case LIGHT_BLUE -> Blocks.LIGHT_BLUE_WOOL.asItem();
                        case YELLOW -> Blocks.YELLOW_WOOL.asItem();
                        case LIME -> Blocks.LIME_WOOL.asItem();
                        case PINK -> Blocks.PINK_WOOL.asItem();
                        case GRAY -> Blocks.GRAY_WOOL.asItem();
                        case LIGHT_GRAY -> Blocks.LIGHT_GRAY_WOOL.asItem();
                        case CYAN -> Blocks.CYAN_WOOL.asItem();
                        case PURPLE -> Blocks.PURPLE_WOOL.asItem();
                        case BLUE -> Blocks.BLUE_WOOL.asItem();
                        case BROWN -> Blocks.BROWN_WOOL.asItem();
                        case GREEN -> Blocks.GREEN_WOOL.asItem();
                        case RED -> Blocks.RED_WOOL.asItem();
                        case BLACK -> Blocks.BLACK_WOOL.asItem();
                    };
                    int left = total;
                    while (left > 0) {
                        int give = Math.min(left, 64);
                        sheep.spawnAtLocation(new ItemStack(woolItem, give));
                        left -= give;
                    }
                    sheep.setSheared(true);
                    // damage shears
                    int dura;
                    switch (com.bokkchoy.mergefeel.config.MergeConfig.SHEEP_BULK_DURA_MODE.get()) {
                        case COUNT -> dura = count;
                        case SQRT_COUNT -> dura = (int) Math.ceil(Math.sqrt(count));
                        case FIXED -> dura = Math.max(1, com.bokkchoy.mergefeel.config.MergeConfig.SHEEP_BULK_DURA_FIXED.get());
                        default -> dura = count;
                    }
                    held.hurtAndBreak(dura, player, pl -> pl.broadcastBreakEvent(e.getHand()));
                    long until = e.getLevel().getGameTime() + 40;
                    sheep.getPersistentData().putLong(NBT_NO_MERGE_UNTIL, until);
                    return;
                }
            }
        }

        if (!(e.getTarget() instanceof Animal animal)) return;

        Player player = (Player) e.getEntity();

        if (!animal.isFood(e.getItemStack())) {

            return;

        }

        // If animal is in breeding cooldown, block interaction
        if (animal.getAge() > 0) {

            e.setCanceled(true);

            e.setCancellationResult(InteractionResult.FAIL);

            return;

        }

        int count = getCount(animal);

        if (count > 1) {

            unstackOne(animal, player);

            // Cancel vanilla breeding processing; require a second click to feed/breed
            e.setCanceled(true);

            e.setCancellationResult(InteractionResult.SUCCESS);

            return;

        }

// ไม่ต้องยกเลิก event เพื่อให้การ Breeding ทำงาน

    }



    private static Mob unstackOutOne(Mob m, Player player) {

        int count = getCount(m);

        if (count <= 1) return null;

        Level level = m.level();

        if (level.isClientSide) return null;

        Mob clone = createClonedMob(m);

        if (clone == null) return null;

        double dx = (level.random.nextBoolean() ? 0.6 : -0.6);

        double dz = (level.random.nextBoolean() ? 0.6 : -0.6);

        clone.moveTo(m.getX()+dx, m.getY(), m.getZ()+dz, m.getYRot(), m.getXRot());

        setCount(m, count - 1);

        refreshName(m, count - 1);

        setCount(clone, 1);

        refreshName(clone, 1);

        long until = level.getGameTime() + 60;

        m.getPersistentData().putLong(NBT_NO_MERGE_UNTIL, until);

        clone.getPersistentData().putLong(NBT_NO_MERGE_UNTIL, until);

        level.addFreshEntity(clone);

        return clone;
    }

    private static void unstackOne(Mob m, Player player) {

        int count = getCount(m);

        if (count <= 1) return;

        Level level = m.level();

        if (level.isClientSide) return;

        Mob clone = createClonedMob(m);

        if (clone == null) return;

        double dx = (level.random.nextBoolean() ? 0.6 : -0.6);

        double dz = (level.random.nextBoolean() ? 0.6 : -0.6);

        clone.moveTo(m.getX()+dx, m.getY(), m.getZ()+dz, m.getYRot(), m.getXRot());

        setCount(m, count - 1);

        refreshName(m, count - 1);

        setCount(clone, 1);

        refreshName(clone, 1);

        long until = level.getGameTime() + 60;

        m.getPersistentData().putLong(NBT_NO_MERGE_UNTIL, until);

        clone.getPersistentData().putLong(NBT_NO_MERGE_UNTIL, until);

        level.addFreshEntity(clone);

    }

    public static int unstackAllInArea(Level level, AABB box, Player player) {
        if (level.isClientSide) return 0;
        List<Mob> mobs = level.getEntitiesOfClass(Mob.class, box, m -> m.isAlive());
        int totalSplits = 0;
        for (Mob m : mobs) {
            int count = getCount(m);
            if (count <= 1) continue;
            int safety = Math.min(count - 1, 32); // ป้องกันค้าง tick จำกัดไม่เกิน 32 ตัวต่อม็อบ
            int splits = 0;
            for (int i = 0; i < safety && getCount(m) > 1; i++) {
                unstackOne(m, player);
                splits++;
            }
            totalSplits += splits;
            if (totalSplits >= 64) break; // Hard cap ป้องกัน lag bomb
        }
        return totalSplits;
    }



    private void mergeGroup(Level level, List<Mob> mobs, double r) {

        for (Mob a : mobs) {

            maybeReleaseInvuln(a, level);

            if (!a.isAlive() || a.isRemoved() || !canParticipate(a)) continue;

            int total = getCount(a);

            boolean strict = com.bokkchoy.mergefeel.config.MergeConfig.MOB_STRICT_NBT.get();

            AABB around = a.getBoundingBox().inflate(Math.min(r, 8.0));

            List<Mob> near = level.getEntitiesOfClass(Mob.class, around, m -> m != a && canParticipate(m));

            for (Mob b : near) {

                maybeReleaseInvuln(b, level);

                if (!b.isAlive() || b.isRemoved()) continue;

                if (!sameStackGroup(a, b, strict)) continue;

                total += getCount(b);

                b.discard();

            }

            setCount(a, total);

            refreshName(a, total);

        }

    }



    private static void maybeReleaseInvuln(Mob m, Level level) {

        CompoundTag tag = m.getPersistentData();

        if (m.isInvulnerable() && tag.contains(NBT_INVULN_UNTIL)) {

            long when = tag.getLong(NBT_INVULN_UNTIL);

            if (level.getGameTime() >= when) {

                m.setInvulnerable(false);

                tag.remove(NBT_INVULN_UNTIL);

            }

        }

    }



    private static boolean canParticipate(Mob m) {

// กันรวมทันทีหลังแตกกอง/แยกกอง

        long blockUntil = m.getPersistentData().getLong(NBT_NO_MERGE_UNTIL);

        if (blockUntil > 0 && m.level().getGameTime() < blockUntil) return false;



// เพิ่มบรรทัดนี้: ถ้าเป็นสัตว์และกำลัง In Love อยู่ อย่ารวมสแตค

        if (m instanceof Animal an && an.isInLove()) return false;



        int grace = Math.max(0, com.bokkchoy.mergefeel.config.MergeConfig.MOB_POST_SPAWN_GRACE_TICKS.get());

        if (m.tickCount < grace) return false;



        if (com.bokkchoy.mergefeel.config.MergeConfig.MOB_EXCLUDE_NPC.get() && (m instanceof Villager || m instanceof WanderingTrader || m instanceof IronGolem))

            return false;

        if (!com.bokkchoy.mergefeel.config.MergeConfig.MOB_INCLUDE_BOSS.get() && (m instanceof WitherBoss || m instanceof EnderDragon))

            return false;



        if (m.isPersistenceRequired()) return false;

        if (m.isLeashed()) return false;

        // Respect user/server-configured excluded types (supports modded entities; namespace wildcards like 'modid:*')
        String typeId = m.getType().builtInRegistryHolder().key().location().toString();
        if (isExcludedType(typeId)) return false;

        return m.getPassengers().isEmpty() && m.getVehicle() == null;

    }

    private static boolean isExcludedType(String typeId) {
        var ex = com.bokkchoy.mergefeel.config.MergeConfig.MOB_EXCLUDED_TYPES.get();
        for (String p : ex) {
            if (p == null) continue;
            p = p.trim();
            if (p.isEmpty()) continue;
            // exact match
            if (p.equals(typeId)) return true;
            // namespace wildcard: modid:*
            if (p.endsWith(":*")) {
                String ns = p.substring(0, p.length() - 2);
                int idx = typeId.indexOf(':');
                if (idx > 0) {
                    String typeNs = typeId.substring(0, idx);
                    if (typeNs.equals(ns)) return true;
                }
            } else if (p.endsWith("*")) { // generic prefix wildcard support
                String prefix = p.substring(0, p.length() - 1);
                if (typeId.startsWith(prefix)) return true;
            }
        }
        return false;
    }



    private static boolean sameStackGroup(Mob a, Mob b, boolean strict) {

        if (a.getType() != b.getType()) return false;

        if (!sameBabyFlag(a, b)) return false;

        if (!sameSizeIfSlime(a, b)) return false;
        if (!sameShearedIfSheep(a, b)) return false;
        if (!sameColorIfSheep(a, b)) return false;

        if (!sameBreedingCooldownIfAnimal(a, b)) return false;

        if (maxHealth(a) != maxHealth(b)) return false;

        if (!strict) return true;

        return equalNbtIgnoringKeys(a, b);

    }



    private static double maxHealth(Mob m) {

        return m.getMaxHealth();

    }



    private static boolean sameBabyFlag(Mob a, Mob b) {

        boolean aBaby = (a instanceof AgeableMob am) && am.isBaby();

        boolean bBaby = (b instanceof AgeableMob bm) && bm.isBaby();

        if (a instanceof Zombie za) aBaby = za.isBaby();

        if (b instanceof Zombie zb) bBaby = zb.isBaby();

        return aBaby == bBaby;

    }



    private static boolean sameSizeIfSlime(Mob a, Mob b) {

        if (a instanceof Slime sa && b instanceof Slime sb) {

            return sa.getSize() == sb.getSize();

        }

        return true;

    }



// Ensure animals in breeding cooldown do not merge with those that are not

    private static boolean sameBreedingCooldownIfAnimal(Mob a, Mob b) {

        if (a instanceof Animal aa && b instanceof Animal bb) {

// If either is a baby, baby grouping is handled elsewhere; ignore cooldown

            boolean aBaby = (a instanceof AgeableMob am) && am.isBaby();

            boolean bBaby = (b instanceof AgeableMob bm) && bm.isBaby();

            if (aBaby || bBaby) return true;

// Adults: check breeding cooldown state equality

            boolean aCd = aa.getAge() > 0; // >0 means breeding cooldown for adults

            boolean bCd = bb.getAge() > 0;

            return aCd == bCd;

        }

        return true;

    }



    private static boolean sameShearedIfSheep(Mob a, Mob b) {
        if (a instanceof Sheep sa && b instanceof Sheep sb) {
            return sa.isSheared() == sb.isSheared();
        }
        return true;
    }

    private static boolean sameColorIfSheep(Mob a, Mob b) {
        if (a instanceof Sheep sa && b instanceof Sheep sb) {
            var ta = sa.getPersistentData();
            var tb = sb.getPersistentData();
            int ca = ta.contains(NBT_SHEEP_COLOR) ? ta.getInt(NBT_SHEEP_COLOR) : sa.getColor().ordinal();
            int cb = tb.contains(NBT_SHEEP_COLOR) ? tb.getInt(NBT_SHEEP_COLOR) : sb.getColor().ordinal();
            if (!ta.contains(NBT_SHEEP_COLOR)) ta.putInt(NBT_SHEEP_COLOR, ca);
            if (!tb.contains(NBT_SHEEP_COLOR)) tb.putInt(NBT_SHEEP_COLOR, cb);
            return ca == cb;
        }
        return true;
    }

    private static boolean equalNbtIgnoringKeys(Mob a, Mob b) {

        CompoundTag ta = snapshotForCompare(a);

        CompoundTag tb = snapshotForCompare(b);

        return ta.equals(tb);

    }



    private static CompoundTag snapshotForCompare(Mob m) {

        CompoundTag tag = new CompoundTag();

        m.saveWithoutId(tag);

        String[] alwaysDrop = {

                "UUID", "UUIDMost", "UUIDLeast",

                "Pos", "Motion", "Rotation",

                "Health", "HurtTime", "HurtBy", "HurtByTimestamp", "DeathTime",

                "Air", "Fire", "PortalCooldown", "FallDistance",

                "OnGround", "NoGravity", "Dimension",

                "CustomName", "CustomNameVisible",

                "Passengers", "RootVehicle"

        };

        for (String k : alwaysDrop) if (tag.contains(k)) tag.remove(k);

        if (com.bokkchoy.mergefeel.config.MergeConfig.MOB_IGNORE_ACTIVE_EFFECTS.get() && tag.contains("ActiveEffects")) {

            tag.remove("ActiveEffects");

        }

        for (String key : com.bokkchoy.mergefeel.config.MergeConfig.MOB_IGNORED_NBT_KEYS.get()) {

            if (tag.contains(key)) tag.remove(key);

        }

        return tag;

    }



    private static int getCount(Mob m) {

        CompoundTag tag = m.getPersistentData();

        return tag.contains(NBT_KEY) ? Math.max(1, tag.getInt(NBT_KEY)) : 1;

    }



    private static void setCount(Mob m, int count) {

        if (count < 1) count = 1;

        m.getPersistentData().putInt(NBT_KEY, count);

    }



    private static void refreshName(Mob m, int total) {

        if (total <= 1) {

            m.setCustomName(null);

            m.setCustomNameVisible(false);

            return;

        }

        Component base = null;

        CompoundTag pd = m.getPersistentData();

        if (pd.contains(NBT_BASE_NAME)) {

            String json = pd.getString(NBT_BASE_NAME);

            try {

                base = net.minecraft.network.chat.Component.Serializer.fromJson(json);

            } catch (Exception ignored) {}

        }

        if (base == null) {

            Component currentCustom = m.getCustomName();

            if (currentCustom != null && !looksLikeOurStackName(currentCustom)) {

                base = currentCustom.copy();

            } else {

                base = m.getType().getDescription().copy();

            }

            String json = net.minecraft.network.chat.Component.Serializer.toJson(base);

            pd.putString(NBT_BASE_NAME, json);

        }

        Component name = Component.empty()

                .append(base)

                .append(Component.literal(" x" + total));

        m.setCustomName(name);

        m.setCustomNameVisible(true);

    }



    private static boolean looksLikeOurStackName(Component c) {

        String s = c.getString().trim();

        int idx = s.lastIndexOf(" x");

        if (idx < 0) return false;

        String tail = s.substring(idx + 2);

        if (tail.isEmpty()) return false;

        for (int i = 0; i < tail.length(); i++) {

            char ch = tail.charAt(i);

            if (ch < '0' || ch > '9') return false;

        }

        return true;

    }



    @SubscribeEvent(priority = EventPriority.HIGHEST)

    public void onMobDeath(LivingDeathEvent e) {

        if (!(e.getEntity() instanceof Mob m)) return;

        int count = getCount(m);

        if (count <= 1) return;

        Level level = m.level();

        if (level.isClientSide) return;

        // ONE_HIT_KILL mode: first mob dies normally; immediately award per-mob loot/XP for remaining (count-1)
        if (com.bokkchoy.mergefeel.mob.MobStackRuntime.getMode() == com.bokkchoy.mergefeel.config.MergeConfig.MobStackMode.ONE_HIT_KILL) {
            int min = com.bokkchoy.mergefeel.config.MergeConfig.MOB_MODE_MIN_STACK.get();
            int max = com.bokkchoy.mergefeel.config.MergeConfig.MOB_MODE_MAX_STACK.get();
            if (count < min || count > max) return;
            if (level instanceof ServerLevel sl) {
                try {
                    int rem = Math.max(0, count - 1);
                    if (rem > 0) {
                        LootTable table = sl.getServer().getLootData().getLootTable(m.getLootTable());
                        LootParams.Builder builder = new LootParams.Builder(sl)
                                .withParameter(LootContextParams.THIS_ENTITY, m)
                                .withParameter(LootContextParams.ORIGIN, m.position())
                                .withParameter(LootContextParams.DAMAGE_SOURCE, e.getSource());
                        boolean anyDrop = false;
                        int rolls = Math.min(rem, 128);
                        for (int i = 0; i < rolls; i++) {
                            for (ItemStack it : table.getRandomItems(builder.create(LootContextParamSets.ENTITY))) {
                                if (!it.isEmpty()) {
                                    anyDrop = true;
                                    m.spawnAtLocation(it);
                                }
                            }
                        }
                        // Guarantee at least one non-empty drop for the whole stack: reroll a few times if needed
                        if (!anyDrop) {
                            for (int tries = 0; tries < 16 && !anyDrop; tries++) {
                                for (ItemStack it : table.getRandomItems(builder.create(LootContextParamSets.ENTITY))) {
                                    if (!it.isEmpty()) {
                                        anyDrop = true;
                                        m.spawnAtLocation(it);
                                        break;
                                    }
                                }
                            }
                        }
                        int xp = m.getExperienceReward();
                        if (xp > 0 && com.bokkchoy.mergefeel.config.MergeConfig.MOB_XP_MULTIPLY_BY_COUNT.get()) {
                            ExperienceOrb.award(sl, m.position(), xp * rem);
                        }
                    }
                } catch (Exception ignore) {}
            }
            return;
        }

        // If we already handled an explosion for this creeper in ExplosionEvent, skip here
        if (m.getPersistentData().getBoolean(NBT_EXPLODE_HANDLED)) {
            // Clear the marker for future events
            m.getPersistentData().remove(NBT_EXPLODE_HANDLED);
            return;
        }

        // Peel one unit off the stack instead of letting the entity die
        e.setCanceled(true);

        setCount(m, count - 1);
        refreshName(m, count - 1);
        m.setHealth(m.getMaxHealth());
        if (e.getSource().is(DamageTypeTags.IS_FIRE) || m.isOnFire()) {
            m.clearFire();
        }

        if (level instanceof ServerLevel sl) {
            try {
                LootTable table = sl.getServer().getLootData().getLootTable(m.getLootTable());
                LootParams.Builder builder = new LootParams.Builder(sl)
                        .withParameter(LootContextParams.THIS_ENTITY, m)
                        .withParameter(LootContextParams.ORIGIN, m.position())
                        .withParameter(LootContextParams.DAMAGE_SOURCE, e.getSource());
                for (ItemStack it : table.getRandomItems(builder.create(LootContextParamSets.ENTITY))) {
                    if (!it.isEmpty()) m.spawnAtLocation(it);
                }
                int xp = m.getExperienceReward();
                if (xp > 0) {
                    ExperienceOrb.award(sl, m.position(), xp);
                }
            } catch (Exception ignore) {}
        }

        // Give brief invulnerability to avoid being re-killed by the same explosion tick
        m.setInvulnerable(true);
        m.getPersistentData().putLong(NBT_INVULN_UNTIL, level.getGameTime() + 15);

    }

}