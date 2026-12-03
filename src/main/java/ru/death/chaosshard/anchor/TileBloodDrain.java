package ru.death.chaosshard.anchor;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import ru.death.chaosshard.ChaosConfig;

import javax.annotation.Nullable;

/** Кровосток: копит кровь мобов поля Жатвы и сливает её в соседние пьедесталы и баки. Трубы тоже могут забирать. */
public class TileBloodDrain extends TileEntity implements ITickable {

    final FluidTank tank = new FluidTank(ChaosConfig.anchor.bloodCapacity) {
        @Override
        public boolean canFillFluidType(FluidStack fluid) {
            Fluid b = BloodDrains.blood();
            return b != null && fluid != null && fluid.getFluid() == b;
        }

        @Override
        protected void onContentsChanged() {
            markDirty();
        }
    };
    private int age;

    {
        tank.setCanFill(false);   // снаружи только забирают, наполняет поле
    }

    public int amount() {
        return tank.getFluidAmount();
    }

    public int capacity() {
        return tank.getCapacity();
    }

    /** Принять кровь; вернёт, сколько вошло. */
    public int receive(int mB) {
        Fluid b = BloodDrains.blood();
        if (b == null || mB <= 0) {
            return 0;
        }
        int n = tank.fillInternal(new FluidStack(b, mB), true);
        if (n > 0 && world instanceof net.minecraft.world.WorldServer) {
            ((net.minecraft.world.WorldServer) world).spawnParticle(net.minecraft.util.EnumParticleTypes.REDSTONE,
                    pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 6, 0.25, 0.05, 0.25, 0.0);
        }
        return n;
    }

    /** Слить в соседей. Вернёт, сколько ушло. */
    public int push() {
        if (tank.getFluidAmount() <= 0) {
            return 0;
        }
        int moved = 0;
        for (EnumFacing f : EnumFacing.values()) {
            if (tank.getFluidAmount() <= 0) {
                break;
            }
            BlockPos q = pos.offset(f);
            if (!world.isBlockLoaded(q)) {
                continue;
            }
            TileEntity te = world.getTileEntity(q);
            if (te == null || te instanceof TileBloodDrain) {
                continue;
            }
            IFluidHandler h = te.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, f.getOpposite());
            if (h == null) {
                continue;
            }
            FluidStack offer = tank.drainInternal(tank.getFluidAmount(), false);
            int n = offer == null ? 0 : h.fill(offer, true);
            if (n > 0) {
                tank.drainInternal(n, true);
                moved += n;
            }
        }
        return moved;
    }

    @Override
    public void onLoad() {
        BloodDrains.add(world, pos);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        BloodDrains.remove(world, pos);
    }

    @Override
    public void onChunkUnload() {
        BloodDrains.remove(world, pos);
    }

    @Override
    public void update() {
        if (world.isRemote) {
            return;
        }
        if (age++ % 20 == 0) {
            BloodDrains.add(world, pos);
        }
        if (age % 10 == 0) {
            push();
        }
    }

    @Override
    public boolean shouldRefresh(World w, BlockPos p, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    @Override
    public boolean hasCapability(Capability<?> cap, @Nullable EnumFacing facing) {
        return cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY || super.hasCapability(cap, facing);
    }

    @Override
    @Nullable
    public <T> T getCapability(Capability<T> cap, @Nullable EnumFacing facing) {
        if (cap == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(tank);
        }
        return super.getCapability(cap, facing);
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tank.writeToNBT(tag);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        tank.readFromNBT(tag);
    }
}
