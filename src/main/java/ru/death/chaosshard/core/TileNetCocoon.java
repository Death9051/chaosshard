package ru.death.chaosshard.core;

/** Кокон: добавляет сети ёмкости. Снятый игроком уносит свою долю запаса в себе. */
public class TileNetCocoon extends TileNetNode {

    /** Доля запаса, которую Кокон унесёт, если его снимет игрок (считается до того, как блок исчезнет). */
    long carried;

    @Override
    public void register() {
        CoreNet.Net n = net();
        if (n == null) {
            return;
        }
        Integer was = n.cocoons.put(key(), CoreNet.cocoonCapacity());
        if (was == null || was != CoreNet.cocoonCapacity()) {
            dirtyNet();
        }
    }

    @Override
    public void unregister() {
        CoreNet.Net n = net();
        if (n != null && n.cocoons.remove(key()) != null) {
            dirtyNet();
        }
    }

    /** Отнять у сети долю этого Кокона: ёмкость Кокона к ёмкости сети, не больше его ёмкости. */
    public long takeShare() {
        CoreNet.Net n = net();
        if (n == null || !n.cocoons.containsKey(key())) {
            return 0;
        }
        long cap = n.capacity();
        int mine = n.cocoons.get(key());
        long share = cap <= 0 ? 0 : Math.min(mine, n.energy * mine / cap);
        n.energy -= share;
        dirtyNet();
        return share;
    }

    @Override
    protected void work(CoreNet.Net n) {
    }

    @Override
    public void update() {
        if (world.isRemote) {
            return;
        }
        if (age++ % 200 == 0) {
            register();
        }
        if (age % 40 == 0 && getOwner() != null) {
            // мембрана светится по заполнению сети
            net.minecraft.block.state.IBlockState s = world.getBlockState(pos);
            if (s.getBlock() instanceof BlockCocoon) {
                int f = BlockCocoon.fillOf(net());
                if (s.getValue(BlockCocoon.FILL) != f) {
                    world.setBlockState(pos, s.withProperty(BlockCocoon.FILL, f), 2);
                }
            }
        }
    }
}
