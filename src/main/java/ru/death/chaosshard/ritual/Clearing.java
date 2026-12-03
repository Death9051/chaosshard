package ru.death.chaosshard.ritual;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockStem;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Расчистка: в круге радиуса R вокруг места удара сферы уходят деревья (стволы и живая листва), кусты, трава,
 * цветы, лианы и огромные грибы. Постройки не трогает: брёвна снимаются, только если рядом природная листва,
 * посевы и всё из Осколка остаются. Древесина и всё, что упало с листвы, ложатся у места удара.
 * Работает по нескольку сотен столбцов за тик, чтобы большой круг не подвешивал сервер; незагруженные чанки пропускает.
 */
public final class Clearing {

    /** Сколько столбцов за тик. */
    public static final int COLUMNS_PER_TICK = 400;

    private static final List<Job> JOBS = new ArrayList<>();
    private static boolean registered;

    private Clearing() {
    }

    static final class Job {
        final WorldServer world;
        final BlockPos center;
        final int radius;
        int index;
        int removed;
        final List<ItemStack> loot = new ArrayList<>();

        Job(WorldServer world, BlockPos center, int radius) {
            this.world = world;
            this.center = center;
            this.radius = radius;
        }

        int side() {
            return 2 * radius + 1;
        }

        boolean done() {
            return index >= side() * side();
        }
    }

    /** Начать расчистку. Всегда удаётся (сфера тратится). */
    public static boolean start(EntityPlayerMP p, World world, BlockPos pos, int radius) {
        if (!(world instanceof WorldServer)) {
            return false;
        }
        if (!registered) {
            MinecraftForge.EVENT_BUS.register(new Clearing.Ticker());
            registered = true;
        }
        JOBS.add(new Job((WorldServer) world, pos.toImmutable(), radius));
        if (p != null) {
            p.sendStatusMessage(ru.death.chaosshard.breach.Breach.grimoire("chaosshard.ritual.clearing.start", radius), true);
        }
        return true;
    }

    /** Для тестов: довести все начатые расчистки до конца сразу. Вернёт, сколько блоков снято. */
    public static int finishAll() {
        int n = 0;
        while (!JOBS.isEmpty()) {
            Job j = JOBS.get(0);
            while (!j.done()) {
                step(j, Integer.MAX_VALUE);
            }
            finish(j);
            n += j.removed;
            JOBS.remove(0);
        }
        return n;
    }

    public static final class Ticker {
        @SubscribeEvent
        public void onTick(TickEvent.ServerTickEvent e) {
            if (e.phase != TickEvent.Phase.END || JOBS.isEmpty()) {
                return;
            }
            Iterator<Job> it = JOBS.iterator();
            while (it.hasNext()) {
                Job j = it.next();
                step(j, COLUMNS_PER_TICK);
                if (j.done()) {
                    finish(j);
                    it.remove();
                }
            }
        }
    }

    private static void step(Job j, int columns) {
        int side = j.side(), r = j.radius;
        for (int n = 0; n < columns && !j.done(); j.index++) {
            int dx = j.index % side - r, dz = j.index / side - r;
            if (dx * dx + dz * dz > r * r) {
                continue;
            }
            n++;
            column(j, j.center.getX() + dx, j.center.getZ() + dz);
        }
    }

    /** Один столбец: сверху вниз до земли. */
    private static void column(Job j, int x, int z) {
        WorldServer w = j.world;
        BlockPos top = new BlockPos(x, 0, z);
        if (!w.isBlockLoaded(top)) {
            return;
        }
        int y = Math.min(w.getHeight() - 1, w.getHeight(x, z) + 1);
        int floor = Math.max(1, j.center.getY() - 48);
        boolean canopy = false;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (; y >= floor; y--) {
            p.setPos(x, y, z);
            IBlockState s = w.getBlockState(p);
            Block b = s.getBlock();
            if (b.isAir(s, w, p)) {
                continue;
            }
            if (ours(b)) {
                return;
            }
            if (naturalLeaves(s, w, p)) {
                canopy = true;
                take(j, s, p, true);
                continue;
            }
            if (isLog(s, w, p)) {
                if (canopy || leavesNear(w, p)) {
                    take(j, s, p, true);
                    continue;
                }
                return;   // бревно без листвы рядом: похоже на постройку
            }
            if (plant(s, b)) {
                take(j, s, p, b instanceof net.minecraft.block.BlockHugeMushroom);
                continue;
            }
            return;      // земля, камень, вода, постройка — дальше вниз не идём
        }
    }

    static boolean ours(Block b) {
        return b.getRegistryName() != null && "chaosshard".equals(b.getRegistryName().getNamespace());
    }

    static boolean naturalLeaves(IBlockState s, World w, BlockPos p) {
        if (!s.getBlock().isLeaves(s, w, p)) {
            return false;
        }
        // листва, поставленная игроком, у ванильной и большинства модовых не опадает: её не трогаем
        if (s.getPropertyKeys().contains(BlockLeaves.DECAYABLE)) {
            return s.getValue(BlockLeaves.DECAYABLE);
        }
        return true;
    }

    static boolean isLog(IBlockState s, World w, BlockPos p) {
        return s.getBlock().isWood(w, p) || s.getBlock() instanceof net.minecraft.block.BlockLog;
    }

    private static boolean leavesNear(World w, BlockPos p) {
        for (BlockPos q : BlockPos.getAllInBoxMutable(p.add(-2, -1, -2), p.add(2, 3, 2))) {
            IBlockState s = w.getBlockState(q);
            if (naturalLeaves(s, w, q)) {
                return true;
            }
        }
        return false;
    }

    static boolean plant(IBlockState s, Block b) {
        if (b instanceof BlockCrops || b instanceof BlockStem || b instanceof net.minecraft.block.BlockNetherWart
                || b instanceof net.minecraft.block.BlockCocoa || b == Blocks.REEDS || b == Blocks.SNOW_LAYER) {
            return false;   // посевы и тростник — чьи-то
        }
        Material m = s.getMaterial();
        return b instanceof net.minecraft.block.BlockBush || b instanceof net.minecraft.block.BlockVine
                || b instanceof net.minecraft.block.BlockHugeMushroom || b == Blocks.CACTUS
                || m == Material.PLANTS || m == Material.VINE;
    }

    private static void take(Job j, IBlockState s, BlockPos p, boolean keepDrops) {
        WorldServer w = j.world;
        if (keepDrops) {
            NonNullList<ItemStack> drops = NonNullList.create();
            s.getBlock().getDrops(drops, w, p, s, 0);
            for (ItemStack d : drops) {
                add(j.loot, d);
            }
        }
        if (j.removed % 40 == 0) {
            w.playEvent(2001, p.toImmutable(), Block.getStateId(s));
        }
        w.setBlockState(p.toImmutable(), Blocks.AIR.getDefaultState(), 2);
        j.removed++;
    }

    private static void add(List<ItemStack> loot, ItemStack d) {
        if (d.isEmpty()) {
            return;
        }
        for (ItemStack s : loot) {
            if (ItemStack.areItemsEqual(s, d) && ItemStack.areItemStackTagsEqual(s, d) && s.getCount() < s.getMaxStackSize()) {
                int k = Math.min(d.getCount(), s.getMaxStackSize() - s.getCount());
                s.grow(k);
                d.shrink(k);
                if (d.isEmpty()) {
                    return;
                }
            }
        }
        loot.add(d.copy());
    }

    private static void finish(Job j) {
        WorldServer w = j.world;
        BlockPos c = j.center.up();
        for (ItemStack s : j.loot) {
            EntityItem ei = new EntityItem(w, c.getX() + 0.5, c.getY() + 0.2, c.getZ() + 0.5, s);
            ei.motionX = ei.motionY = ei.motionZ = 0;
            w.spawnEntity(ei);
        }
        w.spawnParticle(net.minecraft.util.EnumParticleTypes.SPELL_WITCH, c.getX() + 0.5, c.getY() + 0.5, c.getZ() + 0.5, 40, 1, 0.5, 1, 0.05);
        w.playSound(null, c, net.minecraft.init.SoundEvents.EVOCATION_ILLAGER_CAST_SPELL, net.minecraft.util.SoundCategory.BLOCKS, 1F, 0.8F);
    }

    /** Сколько снято и сколько добычи у последней законченной (для тестов: последний вызов finishAll). */
    static int lootCount(List<ItemStack> loot) {
        int n = 0;
        for (ItemStack s : loot) {
            n += s.getCount();
        }
        return n;
    }
}
