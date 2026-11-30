package ru.death.chaosshard.core;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import ru.death.chaosshard.ChaosConfig;

import javax.annotation.Nullable;

/** Корень: пьёт энергию у соседей (генераторов, кабелей, батарей) в сеть. Кабели могут и сами вливать в него. */
public class TileNetRoot extends TileNetNode {

    @Override
    public void register() {
        CoreNet.Net n = net();
        if (n != null && n.roots.put(key(), true) == null) {
            dirtyNet();
        }
    }

    @Override
    public void unregister() {
        CoreNet.Net n = net();
        if (n != null && n.roots.remove(key()) != null) {
            dirtyNet();
        }
    }

    @Override
    protected void work(CoreNet.Net n) {
        long left = Math.min(ChaosConfig.core.rootRate, n.capacity() - n.energy);
        for (EnumFacing f : EnumFacing.VALUES) {
            if (left <= 0) {
                return;
            }
            TileEntity te = world.getTileEntity(pos.offset(f));
            if (te == null || te instanceof TileNetNode || te instanceof ru.death.chaosshard.lair.TileLair) {
                continue;
            }
            IEnergyStorage es = te.getCapability(CapabilityEnergy.ENERGY, f.getOpposite());
            if (es != null && es.canExtract()) {
                int got = es.extractEnergy((int) Math.min(Integer.MAX_VALUE, left), false);
                n.put(got, false);
                left -= got;
            }
        }
    }

    private final IEnergyStorage in = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            CoreNet.Net n = net();
            return n == null || !n.awake() ? 0 : (int) n.put(Math.min(maxReceive, ChaosConfig.core.rootRate), simulate);
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            return 0;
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
            return false;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    };

    @Override
    public boolean hasCapability(Capability<?> cap, @Nullable EnumFacing facing) {
        return cap == CapabilityEnergy.ENERGY || super.hasCapability(cap, facing);
    }

    @Override
    public <T> T getCapability(Capability<T> cap, @Nullable EnumFacing facing) {
        return cap == CapabilityEnergy.ENERGY ? CapabilityEnergy.ENERGY.cast(in) : super.getCapability(cap, facing);
    }
}
