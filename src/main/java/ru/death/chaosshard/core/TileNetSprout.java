package ru.death.chaosshard.core;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import ru.death.chaosshard.ChaosConfig;

import javax.annotation.Nullable;

/**
 * Отросток: кормит соседние машины из сети. На осквернённой земле хозяина — почти без предела,
 * за её пределами — по уровню лучшего Ядра (2/8/32 тыс. FE за тик).
 */
public class TileNetSprout extends TileNetNode {

    @Override
    public void register() {
        CoreNet.Net n = net();
        if (n != null && n.sprouts.put(key(), true) == null) {
            dirtyNet();
        }
    }

    @Override
    public void unregister() {
        CoreNet.Net n = net();
        if (n != null && n.sprouts.remove(key()) != null) {
            dirtyNet();
        }
    }

    /** Предел отдачи за тик здесь. */
    public int rate(CoreNet.Net n) {
        return onLand() ? ChaosConfig.core.sproutRate : n.outsideRate();
    }

    @Override
    protected void work(CoreNet.Net n) {
        long left = Math.min(rate(n), n.energy);
        for (EnumFacing f : EnumFacing.VALUES) {
            if (left <= 0) {
                return;
            }
            TileEntity te = world.getTileEntity(pos.offset(f));
            if (te == null || te instanceof TileNetNode || te instanceof ru.death.chaosshard.lair.TileLair) {
                continue;
            }
            IEnergyStorage es = te.getCapability(CapabilityEnergy.ENERGY, f.getOpposite());
            if (es != null && es.canReceive()) {
                int sent = es.receiveEnergy((int) Math.min(Integer.MAX_VALUE, left), false);
                n.take(sent, false);
                left -= sent;
            }
        }
    }

    private final IEnergyStorage outlet = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            return 0;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            CoreNet.Net n = net();
            return n == null || !n.awake() ? 0 : (int) n.take(Math.min(maxExtract, rate(n)), simulate);
        }

        @Override
        public int getEnergyStored() {
            CoreNet.Net n = net();
            return n == null ? 0 : (int) Math.min(Integer.MAX_VALUE, n.energy);
        }

        @Override
        public int getMaxEnergyStored() {
            CoreNet.Net n = net();
            return n == null ? 0 : (int) Math.min(Integer.MAX_VALUE, n.capacity());
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return false;
        }
    };

    @Override
    public boolean hasCapability(Capability<?> cap, @Nullable EnumFacing facing) {
        return cap == CapabilityEnergy.ENERGY || super.hasCapability(cap, facing);
    }

    @Override
    public <T> T getCapability(Capability<T> cap, @Nullable EnumFacing facing) {
        return cap == CapabilityEnergy.ENERGY ? CapabilityEnergy.ENERGY.cast(outlet) : super.getCapability(cap, facing);
    }
}
