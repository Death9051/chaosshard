package ru.death.chaosshard.core;

import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import ru.death.chaosshard.ChaosConfig;
import ru.death.chaosshard.init.ModBlocks;

import javax.annotation.Nullable;

/** Желудок: переваривает органику в жижу; жижей подкармливает растущие постройки рядом. Принимает из воронок и жуков. */
public class TileStomach extends TileEntity implements ITickable {

    public static final int SLOTS = 9;

    public final ItemStackHandler inv = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return Stomachs.value(stack) > 0;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return Stomachs.value(stack) > 0 ? super.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        protected void onContentsChanged(int slot) {
            markDirty();
        }
    };
    int juice;
    private int age;

    public int juice() {
        return juice;
    }

    public int stored() {
        int n = 0;
        for (int i = 0; i < SLOTS; i++) {
            n += inv.getStackInSlot(i).getCount();
        }
        return n;
    }

    /** Отдать amount жижи, если есть. */
    public boolean spend(int amount) {
        if (juice < amount) {
            return false;
        }
        juice -= amount;
        markDirty();
        return true;
    }

    /** Положить стопку; вернёт остаток. */
    public ItemStack insert(ItemStack s) {
        ItemStack left = s;
        for (int i = 0; i < SLOTS && !left.isEmpty(); i++) {
            left = inv.insertItem(i, left, false);
        }
        return left;
    }

    /** Переварить одну штуку, если есть место для жижи. */
    public boolean digest() {
        int cap = ChaosConfig.core.stomachCapacity;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack s = inv.getStackInSlot(i);
            int v = Stomachs.value(s);
            if (v > 0 && juice + v <= cap) {
                inv.extractItem(i, 1, false);
                juice += v;
                markDirty();
                return true;
            }
        }
        return false;
    }

    @Override
    public void onLoad() {
        Stomachs.add(world, pos);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        Stomachs.remove(world, pos);
    }

    @Override
    public void onChunkUnload() {
        Stomachs.remove(world, pos);
    }

    @Override
    public void update() {
        if (world.isRemote) {
            return;
        }
        if (age++ % 20 == 0) {
            Stomachs.add(world, pos);
        }
        if (age % ChaosConfig.core.stomachDigestTicks == 0 && digest() && world.rand.nextInt(3) == 0) {
            world.playSound(null, pos, net.minecraft.init.SoundEvents.ENTITY_PLAYER_BURP, net.minecraft.util.SoundCategory.BLOCKS, 0.4F, 0.6F);
        }
        if (age % 20 == 0) {
            IBlockState s = world.getBlockState(pos);
            boolean fed = juice > 0;
            if (s.getBlock() == ModBlocks.STOMACH && s.getValue(BlockStomach.FED) != fed) {
                world.setBlockState(pos, s.withProperty(BlockStomach.FED, fed), 3);
            }
        }
    }

    @Override
    public boolean shouldRefresh(World w, BlockPos p, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    @Override
    public boolean hasCapability(Capability<?> cap, @Nullable EnumFacing facing) {
        return cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(cap, facing);
    }

    @Override
    @Nullable
    public <T> T getCapability(Capability<T> cap, @Nullable EnumFacing facing) {
        if (cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(inv);
        }
        return super.getCapability(cap, facing);
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setTag("Inv", inv.serializeNBT());
        tag.setInteger("Juice", juice);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        inv.deserializeNBT(tag.getCompoundTag("Inv"));
        juice = tag.getInteger("Juice");
    }
}
