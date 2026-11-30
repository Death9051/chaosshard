package ru.death.chaosshard.core;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import ru.death.chaosshard.ChaosConfig;

import java.util.List;
import java.util.UUID;

/**
 * Жук-переносчик: сидит на грани инвентаря. «Отдаёт» — раз в полсекунды вытаскивает предметы и несёт их
 * принимающим жукам того же хозяина с тем же каналом (по кругу). В своём мире бесплатно, в другой — за энергию сети.
 * Фильтр из 9 ячеек: пусто — всё, иначе только такие предметы (у принимающего — только такие принимает).
 */
public class TileCarrierBeetle extends TileEntity implements ITickable {

    public static final int FILTER = 9;
    public static final int CHANNEL_MAX = 24;

    private UUID owner;
    private boolean receive;
    private String channel = "1";
    public final ItemStackHandler filter = new ItemStackHandler(FILTER) {
        @Override
        protected void onContentsChanged(int slot) {
            markDirty();
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }
    };
    private int age, turn;
    /** Сколько перенёс всего (для окна). */
    private long moved;

    public UUID getOwner() {
        return owner;
    }

    public boolean receives() {
        return receive;
    }

    public String channel() {
        return channel;
    }

    public long moved() {
        return moved;
    }

    public void setOwner(UUID o) {
        owner = o;
        markDirty();
        register();
    }

    /** Режим и канал из окна. */
    public void configure(boolean receive, String channel) {
        unregister();
        this.receive = receive;
        String c = channel == null ? "" : channel.trim();
        this.channel = c.isEmpty() ? "1" : c.length() > CHANNEL_MAX ? c.substring(0, CHANNEL_MAX) : c;
        markDirty();
        register();
        sync();
    }

    public EnumFacing facing() {
        return world.getBlockState(pos).getValue(BlockCarrierBeetle.FACING);
    }

    /** Инвентарь, на котором сидит жук. */
    public IItemHandler target() {
        EnumFacing f = facing();
        TileEntity te = world.getTileEntity(pos.offset(f.getOpposite()));
        return te == null ? null : te.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, f);
    }

    private CoreNet.Net net() {
        return owner == null || world == null || world.isRemote ? null : CoreNet.of(world, owner);
    }

    private String key() {
        return CoreNet.key(world.provider.getDimension(), pos);
    }

    public void register() {
        CoreNet.Net n = net();
        if (n == null) {
            return;
        }
        Boolean was = n.beetles.computeIfAbsent(channel, k -> new java.util.LinkedHashMap<>()).put(key(), receive);
        if (was == null || was != receive) {
            CoreNet.get(world).markDirty();
        }
    }

    public void unregister() {
        CoreNet.Net n = net();
        if (n == null) {
            return;
        }
        java.util.Map<String, Boolean> m = n.beetles.get(channel);
        if (m != null && m.remove(key()) != null) {
            if (m.isEmpty()) {
                n.beetles.remove(channel);
            }
            CoreNet.get(world).markDirty();
        }
    }

    public boolean passes(ItemStack s) {
        boolean any = false;
        for (int i = 0; i < FILTER; i++) {
            ItemStack f = filter.getStackInSlot(i);
            if (!f.isEmpty()) {
                any = true;
                if (ItemStack.areItemsEqual(f, s)) {
                    return true;
                }
            }
        }
        return !any;
    }

    @Override
    public void update() {
        if (world.isRemote) {
            return;
        }
        if (age++ % 200 == 0) {
            register();
        }
        if (!receive && age % ChaosConfig.core.beetleInterval == 0) {
            carry();
        }
    }

    /** Один заход: до beetleBatch предметов из своего инвентаря — принимающим жукам канала. Возвращает, сколько перенёс. */
    public int carry() {
        CoreNet.Net n = net();
        IItemHandler src = target();
        if (n == null || src == null) {
            return 0;
        }
        List<String> to = n.receivers(channel);
        to.remove(key());
        if (to.isEmpty()) {
            return 0;
        }
        int budget = ChaosConfig.core.beetleBatch, done = 0;
        int dim = world.provider.getDimension();
        for (int slot = 0; slot < src.getSlots() && budget > 0; slot++) {
            ItemStack peek = src.extractItem(slot, budget, true);
            if (peek.isEmpty() || !passes(peek)) {
                continue;
            }
            for (int k = 0; k < to.size() && !peek.isEmpty() && budget > 0; k++) {
                String rk = to.get((turn + k) % to.size());
                int rdim = CoreNet.dimOf(rk);
                WorldServer rw = DimensionManager.getWorld(rdim);
                BlockPos rp = CoreNet.posOf(rk);
                if (rw == null || !rw.isBlockLoaded(rp)) {
                    continue;
                }
                TileEntity rte = rw.getTileEntity(rp);
                if (!(rte instanceof TileCarrierBeetle)) {
                    continue;
                }
                TileCarrierBeetle r = (TileCarrierBeetle) rte;
                if (!r.receive || !channel.equals(r.channel) || owner == null || !owner.equals(r.owner) || !r.passes(peek)) {
                    continue;
                }
                IItemHandler dst = r.target();
                if (dst == null) {
                    continue;
                }
                boolean far = rdim != dim;
                int cost = far ? ChaosConfig.core.beetleDimCost : 0;
                int count = peek.getCount();
                if (cost > 0) {
                    if (!n.awake()) {
                        continue;
                    }
                    count = (int) Math.min(count, n.energy / cost);
                }
                if (count <= 0) {
                    continue;
                }
                ItemStack offer = ItemHandlerHelper.copyStackWithSize(peek, count);
                int fits = count - ItemHandlerHelper.insertItemStacked(dst, offer, true).getCount();
                if (fits <= 0) {
                    continue;
                }
                ItemStack got = src.extractItem(slot, fits, false);
                ItemStack rest = ItemHandlerHelper.insertItemStacked(dst, got, false);
                int put = got.getCount() - rest.getCount();
                if (!rest.isEmpty()) {
                    ItemHandlerHelper.insertItemStacked(src, rest, false);
                }
                if (cost > 0 && put > 0) {
                    n.take((long) put * cost, false);
                }
                done += put;
                budget -= put;
                moved += put;
                r.moved += put;
                r.markDirty();
                peek = src.extractItem(slot, budget, true);
            }
        }
        if (done > 0) {
            turn++;
            markDirty();
        }
        return done;
    }

    void sync() {
        if (world != null && !world.isRemote) {
            net.minecraft.block.state.IBlockState s = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, s, s, 3);
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (owner != null) {
            tag.setUniqueId("Owner", owner);
        }
        tag.setBoolean("Receive", receive);
        tag.setString("Channel", channel);
        tag.setTag("Filter", filter.serializeNBT());
        tag.setLong("Moved", moved);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        owner = tag.hasUniqueId("Owner") ? tag.getUniqueId("Owner") : null;
        receive = tag.getBoolean("Receive");
        channel = tag.hasKey("Channel") ? tag.getString("Channel") : "1";
        if (tag.hasKey("Filter")) {
            filter.deserializeNBT(tag.getCompoundTag("Filter"));
        }
        moved = tag.getLong("Moved");
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager netm, SPacketUpdateTileEntity pkt) {
        readFromNBT(pkt.getNbtCompound());
    }

    @Override
    public boolean shouldRefresh(World w, BlockPos p, net.minecraft.block.state.IBlockState oldState, net.minecraft.block.state.IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }
}
