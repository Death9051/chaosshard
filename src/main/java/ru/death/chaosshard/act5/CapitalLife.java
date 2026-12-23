package ru.death.chaosshard.act5;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import ru.death.chaosshard.ChaosShard;
import ru.death.chaosshard.Tags;
import ru.death.chaosshard.breach.Breach;
import ru.death.chaosshard.structure.BlueprintPlacer;
import ru.death.chaosshard.structure.EntityOrderKnight;
import ru.death.chaosshard.structure.OrderStructureData;
import ru.death.chaosshard.structure.OrderStructures;
import ru.death.chaosshard.structure.bp.Blueprint;
import ru.death.chaosshard.structure.bp.Capital;
import ru.death.chaosshard.structure.bp.Structures;

import java.util.List;
import java.util.Random;

/**
 * Жизнь столицы: место под город готовится заранее (он больше видимых чанков), к воротам ложится дорога,
 * горожане живут по домам и прячутся, когда стража дерётся с игроком. Сами по себе чудовища и железные големы
 * внутри стен не появляются: големы передрались бы со стражей.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class CapitalLife {

    public static final String CITIZEN = "chaosshard_citizen";
    /** С какого расстояния готовить место под город. */
    static final int PREPARE = 260;
    /** Сколько тиков горожане сидят по домам после последней схватки. */
    static final int HIDE = 300;

    private static int warmed;
    private static long alarmUntil;

    // ------------------------------------------------------------------ подготовка места

    /** Загрузить чанки площади понемногу; когда готовы все, поставить город. */
    static void prepare(WorldServer ws, CapitalData d, boolean close) {
        if (!close && job == null) {
            warmed = 0;
            return;
        }
        int r = Capital.H + 8, ring = r + 16;
        int x0 = d.x - ring >> 4, z0 = d.z - ring >> 4, nx = (d.x + ring >> 4) - x0 + 1, nz = (d.z + ring >> 4) - z0 + 1;
        if (warmed < nx * nz) {
            ws.getChunk(x0 + warmed % nx, z0 + warmed / nx);
            warmed++;
            return;
        }
        for (int i = 0; i < nx * nz; i++) {
            ws.getChunk(x0 + i % nx, z0 + i / nx);
        }
        if (!OrderStructures.populated(ws, d.x - r, d.z - r, d.x + r, d.z + r)) {
            warmed = 0;
            return;
        }
        OrderStructureData sd = OrderStructureData.get(ws);
        OrderStructureData.Entry e = sd.byId(d.entry);
        if (e == null || e.state != OrderStructureData.PLANNED) {
            return;
        }
        if (plan == null || job == null || jobWorld != ws || jobEntry != e.id) {
            plan = Structures.build(e.name, new Random(e.seed));
            if (e.y == 0) {
                // высота выбирается один раз: если выйти посреди стройки, она продолжится на том же месте
                OrderStructures.tryPlace(ws, sd, e, plan);
            }
            job = new BlueprintPlacer.Job(ws, plan, e.origin(), e.rot, new Random(e.seed ^ 0x5DEECE66DL));
            jobWorld = ws;
            jobEntry = e.id;
            ChaosShard.LOG.info("Столица строится у {} {} {}", e.x, e.y, e.z);
        }
        if (job.run(SLICE)) {
            OrderStructures.finish(ws, sd, e, plan);
            forget();
        }
    }

    /** Сколько наносекунд за раз тратить на стройку (раз в два тика). */
    static final long SLICE = 30_000_000L;
    private static BlueprintPlacer.Job job;
    private static Blueprint plan;
    private static World jobWorld;
    private static long jobEntry;

    private static void forget() {
        job = null;
        plan = null;
        jobWorld = null;
        warmed = 0;
    }

    @SubscribeEvent
    public static void onUnload(net.minecraftforge.event.world.WorldEvent.Unload event) {
        if (event.getWorld() == jobWorld) {
            forget();
        }
    }

    /** Весь путь, как в игре рядом с местом города, но без ожидания тиков (для автотеста): {порций, самая долгая в мс}. */
    public static int[] buildNow(WorldServer ws) {
        CapitalData d = CapitalData.get(ws);
        long worst = 0;
        int n = 0;
        while (d.state == CapitalData.PLANNED && n < 20000) {
            boolean building = job != null;
            long t = System.nanoTime();
            prepare(ws, d, true);
            if (building) {
                worst = Math.max(worst, System.nanoTime() - t);
            }
            n++;
        }
        return new int[]{n, (int) (worst / 1000000)};
    }

    // ------------------------------------------------------------------ дорога и жители

    /** Дорога от ворот до земли: город может стоять выше или ниже округи. */
    public static void road(World w, BlockPos o, int rot) {
        IBlockState stone = BlueprintPlacer.parse("minecraft:stonebrick");
        int level = 0;
        for (int i = 1; i <= 40; i++) {
            int z = -Capital.H - i;
            BlockPos c = BlueprintPlacer.at(o, 0, 0, z, rot);
            int want = OrderStructures.ground(w, c.getX(), c.getZ()).getY() - 1 - o.getY();
            int step = i <= 4 ? 0 : Integer.compare(want, level);
            int top = step > 0 ? level + 1 : level;
            // спуск и подъём ступенями: ступень смотрит туда, где выше
            IBlockState st = step == 0 ? stone : BlueprintPlacer.parse("minecraft:stone_brick_stairs[facing=" + (step < 0 ? "south" : "north") + "]")
                    .withRotation(BlueprintPlacer.rotation(rot));
            for (int x = -3; x <= 3; x++) {
                for (int y = top + 1; y <= top + 7; y++) {
                    w.setBlockToAir(BlueprintPlacer.at(o, x, y, z, rot));
                }
                w.setBlockState(BlueprintPlacer.at(o, x, top, z, rot), st, 2);
                BlockPos p = BlueprintPlacer.at(o, x, top - 1, z, rot);
                for (int k = 0; k < 24 && p.getY() > 1 && !w.getBlockState(p).isSideSolid(w, p, EnumFacing.UP); k++, p = p.down()) {
                    w.setBlockState(p, stone, 2);
                }
            }
            level += step;
            if (i > 6 && level == want) {
                break;
            }
        }
    }

    /** Поселить горожан: каждый помнит свой дом. */
    public static void settle(WorldServer ws, BlockPos o, int rot, Blueprint b) {
        int n = 0;
        for (Blueprint.Mark m : b.marks) {
            if (!"citizen".equals(m.kind)) {
                continue;
            }
            BlockPos p = BlueprintPlacer.at(o, m.x, m.y, m.z, rot);
            EntityVillager v = new EntityVillager(ws);
            v.setLocationAndAngles(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, ws.rand.nextFloat() * 360, 0);
            v.onInitialSpawn(ws.getDifficultyForLocation(p), null);
            v.enablePersistence();
            v.addTag(CITIZEN);
            v.getEntityData().setLong("ChaosHome", p.toLong());
            v.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(40.0D);
            ws.spawnEntity(v);
            n++;
        }
        ChaosShard.LOG.info("В столице поселились горожане: {}", n);
    }

    public static boolean inCity(World w, double x, double y, double z) {
        if (w.isRemote || w.provider.getDimension() != Breach.luchezariyaDim()) {
            return false;
        }
        CapitalData d = CapitalData.get(w);
        return d.state >= CapitalData.STANDING && Math.abs(x - d.x) <= Capital.H + 6 && Math.abs(z - d.z) <= Capital.H + 6 && y > d.y - 8;
    }

    /** Дерётся ли стража с игроком. */
    static boolean fighting(WorldServer ws, AxisAlignedBB city) {
        return !ws.getEntitiesWithinAABB(EntityOrderKnight.class, city, k -> k.isEntityAlive() && k.getAttackTarget() instanceof EntityPlayer).isEmpty();
    }

    /** Раз в секунду: в тревогу по домам, в мирное время не уходить далеко от дома. */
    public static void people(WorldServer ws, boolean alarm) {
        CapitalData d = CapitalData.get(ws);
        AxisAlignedBB city = new AxisAlignedBB(d.center()).grow(Capital.H + 40, 60, Capital.H + 40);
        List<EntityVillager> all = ws.getEntitiesWithinAABB(EntityVillager.class, city, v -> v.isEntityAlive() && v.getTags().contains(CITIZEN));
        for (EntityVillager v : all) {
            NBTTagCompound data = v.getEntityData();
            if (!data.hasKey("ChaosHome")) {
                continue;
            }
            BlockPos home = BlockPos.fromLong(data.getLong("ChaosHome"));
            double dist = v.getDistanceSq(home);
            if (alarm && dist > 4 || dist > 24 * 24) {
                v.getNavigator().tryMoveToXYZ(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, alarm ? 0.8 : 0.6);
            } else if (alarm) {
                v.getNavigator().clearPath();
            }
        }
    }

    // ------------------------------------------------------------------ события

    @SubscribeEvent
    public static void onTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.world instanceof WorldServer)
                || event.world.provider.getDimension() != Breach.luchezariyaDim()) {
            return;
        }
        WorldServer ws = (WorldServer) event.world;
        long t = ws.getTotalWorldTime();
        if (t % 2 != 0) {
            return;
        }
        CapitalData d = CapitalData.get(ws);
        if (d.state == CapitalData.PLANNED) {
            boolean close = false;
            for (EntityPlayer p : ws.playerEntities) {
                double dx = p.posX - d.x, dz = p.posZ - d.z;
                close |= dx * dx + dz * dz < PREPARE * PREPARE;
            }
            prepare(ws, d, close);
        } else if (d.state >= CapitalData.STANDING && t % 20 == 4 && ws.isBlockLoaded(d.center())) {
            if (fighting(ws, new AxisAlignedBB(d.center()).grow(Capital.H + 6, 48, Capital.H + 6))) {
                if (t > alarmUntil) {
                    ws.playSound(null, d.center().up(12), SoundEvents.BLOCK_NOTE_BELL, SoundCategory.BLOCKS, 6.0F, 0.5F);
                }
                alarmUntil = t + HIDE;
            } else if (alarmUntil > t + HIDE) {
                alarmUntil = 0;   // другой мир с другими часами
            }
            people(ws, t < alarmUntil);
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinWorldEvent event) {
        if (event.getEntity() instanceof EntityIronGolem && !((EntityIronGolem) event.getEntity()).isPlayerCreated()
                && inCity(event.getWorld(), event.getEntity().posX, event.getEntity().posY, event.getEntity().posZ)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (event.getEntityLiving() instanceof IMob && inCity(event.getWorld(), event.getX(), event.getY(), event.getZ())
                && CapitalData.get(event.getWorld()).state < CapitalData.FALLEN) {
            event.setResult(Event.Result.DENY);
        }
    }

    private CapitalLife() {
    }
}
