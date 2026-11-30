package ru.death.chaosshard.core;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/** Блок сети Живого Ядра (Корень, Отросток, Кокон): хозяин и своё место в сети. */
public abstract class TileNetNode extends TileEntity implements ITickable {

    protected UUID owner;
    protected int age;
    private int landCheck = -1;
    private boolean onLand;

    public UUID getOwner() {
        return owner;
    }

    public void setOwner(UUID o) {
        owner = o;
        markDirty();
        register();
    }

    public CoreNet.Net net() {
        return owner == null || world == null || world.isRemote ? null : CoreNet.of(world, owner);
    }

    protected String key() {
        return CoreNet.key(world.provider.getDimension(), pos);
    }

    /** Записать себя в сеть хозяина. */
    public abstract void register();

    /** Убрать себя из сети. */
    public abstract void unregister();

    /** Стоит ли блок на осквернённой земле хозяина (на земле его Якоря). Проверяется раз в 5 секунд. */
    public boolean onLand() {
        if (landCheck < 0 || age - landCheck >= 100) {
            landCheck = age;
            ru.death.chaosshard.anchor.TileAnchor a = ru.death.chaosshard.anchor.TileAnchor.covering(world, pos);
            onLand = a != null && owner != null && owner.equals(a.getOwner());
        }
        return onLand;
    }

    @Override
    public void update() {
        if (world.isRemote) {
            return;
        }
        if (age++ % 200 == 0) {
            register();
        }
        CoreNet.Net n = net();
        if (n != null && n.awake()) {
            work(n);
        }
    }

    protected abstract void work(CoreNet.Net n);

    protected void dirtyNet() {
        CoreNet.get(world).markDirty();
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (owner != null) {
            tag.setUniqueId("Owner", owner);
        }
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        owner = tag.hasUniqueId("Owner") ? tag.getUniqueId("Owner") : null;
    }

    @Override
    public boolean shouldRefresh(net.minecraft.world.World w, BlockPos p, net.minecraft.block.state.IBlockState oldState,
                                 net.minecraft.block.state.IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }
}
