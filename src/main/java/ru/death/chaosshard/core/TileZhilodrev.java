package ru.death.chaosshard.core;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import ru.death.chaosshard.ChaosConfig;
import ru.death.chaosshard.init.ModBlocks;

/**
 * Сердцевина Жилодрева (и Росток до неё). Растит дерево по плану из своего зерна, считает живую листву и ствол:
 * листва даёт энергию в сеть хозяина, ствол — ёмкость сети. Срезанное отрастает, если цел родительский блок.
 */
public class TileZhilodrev extends TileNetNode {

    long seed;
    int cursor;
    boolean grown;
    double progress;
    float speed = 1F;
    int leaves, logs;
    private transient ZhilodrevPlan plan;

    /** Посадить: хозяин, своё зерно формы и своя скорость роста. */
    public void plant(java.util.UUID owner, long seed, float speed) {
        this.seed = seed == 0 ? 1 : seed;
        this.speed = speed;
        plan = null;
        setOwner(owner);
        markDirty();
    }

    public ZhilodrevPlan plan() {
        if (plan == null) {
            plan = ZhilodrevPlan.generate(seed);
        }
        return plan;
    }

    public boolean isHeart() {
        IBlockState s = world.getBlockState(pos);
        return s.getBlock() == ModBlocks.ZHILODREV && s.getValue(BlockZhilodrev.GROWN);
    }

    public int leaves() {
        return leaves;
    }

    public int logs() {
        return logs;
    }

    public boolean grown() {
        return grown;
    }

    /** Выработка, FE за тик. */
    public int rate() {
        return leaves * ChaosConfig.core.treeLeafRate;
    }

    /** Ёмкость, которую дерево даёт сети: ствол и сама Сердцевина. */
    public int capacity() {
        return world != null && isHeart() ? (logs + 1) * ChaosConfig.core.treeLogCapacity : 0;
    }

    /** Насколько выросло, 0..100. */
    public int percent() {
        if (grown) {
            return 100;
        }
        if (world == null || !isHeart()) {
            return 0;
        }
        return Math.min(99, cursor * 100 / Math.max(1, plan().size()));
    }

    public static boolean soil(Block b) {
        return ru.death.chaosshard.anchor.DefiledFarming.soil(b) || b == ModBlocks.DEFILED_FARMLAND || b == ModBlocks.CHAOS_CRUST;
    }

    public boolean onSoil() {
        return soil(world.getBlockState(pos.down()).getBlock());
    }

    @Override
    public void register() {
        CoreNet.Net n = net();
        if (n == null) {
            return;
        }
        int cap = capacity();
        Integer was = n.trees.put(key(), cap);
        if (was == null || was != cap) {
            dirtyNet();
        }
    }

    @Override
    public void unregister() {
        CoreNet.Net n = net();
        if (n != null && n.trees.remove(key()) != null) {
            dirtyNet();
        }
    }

    @Override
    protected void work(CoreNet.Net n) {
        int r = rate();
        if (r > 0) {
            n.put(r, false);
        }
    }

    @Override
    public void update() {
        super.update();
        if (world.isRemote || seed == 0) {
            return;
        }
        if (age % 20 == 0) {
            growTick();
        }
        if (age % 100 == 50) {
            recount();
        }
        if (grown && age % 200 == 100 && getOwner() != null) {
            net.minecraft.entity.player.EntityPlayer p = world.getPlayerEntityByUUID(getOwner());
            if (p instanceof net.minecraft.entity.player.EntityPlayerMP) {
                ru.death.chaosshard.quest.Milestones.grant((net.minecraft.entity.player.EntityPlayerMP) p, "zhilodrev_grown");
            }
        }
    }

    private void growTick() {
        if (!onSoil()) {
            return;
        }
        double step = grown ? ChaosConfig.core.treeRegrowTicks
                : ChaosConfig.core.treeGrowTicks / (double) (plan().size() + 1);
        progress += 20 * speed * Stomachs.boost(world, pos);
        for (int guard = 0; guard < 8 && progress >= step; guard++) {
            progress -= step;
            if (!growOne()) {
                progress = 0;
                break;
            }
        }
        markDirty();
    }

    /** Вырастить один блок. false — расти пока некуда. */
    public boolean growOne() {
        if (!isHeart()) {
            world.setBlockState(pos, ModBlocks.ZHILODREV.getDefaultState().withProperty(BlockZhilodrev.GROWN, true), 3);
            puff(pos, 8);
            register();
            return true;
        }
        ZhilodrevPlan p = plan();
        if (!grown) {
            while (cursor < p.size()) {
                if (tryPlace(cursor++)) {
                    return true;
                }
            }
            grown = true;
            recount();
            return false;
        }
        for (int i = 0; i < p.size(); i++) {
            if (!present(i) && tryPlace(i)) {
                return true;
            }
        }
        return false;
    }

    /** Отладка и тесты: вырастить всё сразу. */
    public void growAll() {
        if (!isHeart()) {
            growOne();
        }
        int guard = 0;
        while (!grown && guard++ < 2000) {
            growOne();
        }
        recount();
    }

    private BlockPos at(int i) {
        int[] q = plan().pos.get(i);
        return pos.add(q[0], q[1], q[2]);
    }

    private IBlockState stateOf(int i) {
        byte t = plan().type.get(i);
        if (t == ZhilodrevPlan.LEAF) {
            return ModBlocks.ZHILODREV_LEAVES.getDefaultState();
        }
        net.minecraft.util.EnumFacing.Axis a = t == ZhilodrevPlan.LOG_X ? net.minecraft.util.EnumFacing.Axis.X
                : t == ZhilodrevPlan.LOG_Z ? net.minecraft.util.EnumFacing.Axis.Z : net.minecraft.util.EnumFacing.Axis.Y;
        return ModBlocks.ZHILODREV_LOG.getDefaultState().withProperty(net.minecraft.block.BlockRotatedPillar.AXIS, a);
    }

    private boolean present(int i) {
        BlockPos b = at(i);
        if (!world.isBlockLoaded(b)) {
            return true;   // не знаем — не трогаем
        }
        Block want = plan().type.get(i) == ZhilodrevPlan.LEAF ? ModBlocks.ZHILODREV_LEAVES : ModBlocks.ZHILODREV_LOG;
        return world.getBlockState(b).getBlock() == want;
    }

    private boolean tryPlace(int i) {
        BlockPos b = at(i);
        if (!world.isBlockLoaded(b) || b.getY() >= world.getHeight() - 1) {
            return false;
        }
        int par = plan().parent.get(i);
        if (par >= 0 && !present(par)) {
            return false;
        }
        IBlockState s = world.getBlockState(b);
        if (s.getMaterial().isLiquid() || !(s.getBlock().isAir(s, world, b) || s.getBlock().isReplaceable(world, b))) {
            return false;
        }
        world.setBlockState(b, stateOf(i), 3);
        if (world.rand.nextInt(3) == 0) {
            puff(b, 2);
        }
        return true;
    }

    private void puff(BlockPos b, int n) {
        if (world instanceof WorldServer) {
            ((WorldServer) world).spawnParticle(EnumParticleTypes.SPELL_WITCH, b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5,
                    n, 0.3, 0.3, 0.3, 0.0);
        }
    }

    /** Пересчитать живую листву и ствол. Если часть дерева в незагруженном чанке — оставить прежний счёт. */
    public void recount() {
        int l = 0, t = 0;
        if (isHeart()) {
            ZhilodrevPlan p = plan();
            for (int i = 0; i < p.size(); i++) {
                BlockPos b = at(i);
                if (!world.isBlockLoaded(b)) {
                    return;
                }
                Block got = world.getBlockState(b).getBlock();
                if (p.type.get(i) == ZhilodrevPlan.LEAF) {
                    l += got == ModBlocks.ZHILODREV_LEAVES ? 1 : 0;
                } else {
                    t += got == ModBlocks.ZHILODREV_LOG ? 1 : 0;
                }
            }
        }
        if (l != leaves || t != logs) {
            leaves = l;
            logs = t;
            markDirty();
            register();
        }
    }

    /** Сердцевина срублена: дерево засыхает и осыпается, ничего не оставляя. */
    public void wither() {
        if (seed == 0) {
            return;
        }
        ZhilodrevPlan p = plan();
        for (int i = p.size() - 1; i >= 0; i--) {
            BlockPos b = at(i);
            if (world.isBlockLoaded(b) && present(i)) {
                world.setBlockState(b, Blocks.AIR.getDefaultState(), 3);
                if (i % 5 == 0 && world instanceof WorldServer) {
                    ((WorldServer) world).spawnParticle(EnumParticleTypes.SMOKE_NORMAL, b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5,
                            3, 0.3, 0.3, 0.3, 0.01);
                }
            }
        }
        leaves = logs = 0;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setLong("Seed", seed);
        tag.setInteger("Cursor", cursor);
        tag.setBoolean("Grown", grown);
        tag.setDouble("Progress", progress);
        tag.setFloat("Speed", speed);
        tag.setInteger("Leaves", leaves);
        tag.setInteger("Logs", logs);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        seed = tag.getLong("Seed");
        cursor = tag.getInteger("Cursor");
        grown = tag.getBoolean("Grown");
        progress = tag.getDouble("Progress");
        speed = tag.hasKey("Speed") ? tag.getFloat("Speed") : 1F;
        leaves = tag.getInteger("Leaves");
        logs = tag.getInteger("Logs");
        plan = null;
    }
}
