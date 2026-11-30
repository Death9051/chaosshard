package ru.death.chaosshard.core;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import ru.death.chaosshard.breach.Breach;

import javax.annotation.Nullable;
import java.util.List;

/** Корень, Отросток и Кокон сети Живого Ядра. ПКМ пустой рукой — короткая сводка сети. */
public class BlockNetNode extends Block {

    public enum Kind {
        ROOT, SPROUT, COCOON
    }

    public static final String TAG_ENERGY = "NetEnergy";
    private static final ThreadLocal<Long> CARRY = ThreadLocal.withInitial(() -> 0L);

    public final Kind kind;

    public BlockNetNode(Kind kind) {
        super(Material.GOURD);
        this.kind = kind;
        setHardness(2.0F);
        setResistance(10.0F);
        setSoundType(SoundType.SLIME);
        setLightLevel(kind == Kind.COCOON ? 0.4F : 0.2F);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        switch (kind) {
            case ROOT:
                return new TileNetRoot();
            case SPROUT:
                return new TileNetSprout();
            default:
                return new TileNetCocoon();
        }
    }

    public static long energyOf(ItemStack s) {
        return s.hasTagCompound() ? s.getTagCompound().getLong(TAG_ENERGY) : 0;
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        if (world.isRemote || !(placer instanceof EntityPlayer)) {
            return;
        }
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileNetNode) {
            TileNetNode n = (TileNetNode) te;
            n.setOwner(placer.getUniqueID());
            long e = energyOf(stack);
            CoreNet.Net net = n.net();
            if (e > 0 && net != null) {
                net.energy += e;   // принесённое Коконом возвращается в сеть целиком
                CoreNet.get(world).markDirty();
            }
        }
    }

    @Override
    public boolean removedByPlayer(IBlockState state, World world, BlockPos pos, EntityPlayer player, boolean willHarvest) {
        if (!world.isRemote) {
            TileEntity te = world.getTileEntity(pos);
            CARRY.set(te instanceof TileNetCocoon && !player.isCreative() ? ((TileNetCocoon) te).takeShare() : 0L);
        }
        return super.removedByPlayer(state, world, pos, player, willHarvest);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            TileEntity te = world.getTileEntity(pos);
            if (te instanceof TileNetNode) {
                ((TileNetNode) te).unregister();
            }
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        ItemStack s = new ItemStack(this);
        long e = CARRY.get();
        CARRY.set(0L);
        if (e > 0) {
            s.setTagCompound(new NBTTagCompound());
            s.getTagCompound().setLong(TAG_ENERGY, e);
        }
        drops.add(s);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                    EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (hand != EnumHand.MAIN_HAND || !player.getHeldItem(hand).isEmpty()) {
            return false;
        }
        if (!world.isRemote) {
            TileEntity te = world.getTileEntity(pos);
            if (!(te instanceof TileNetNode)) {
                return true;
            }
            TileNetNode n = (TileNetNode) te;
            CoreNet.Net net = n.net();
            if (net == null || !player.getUniqueID().equals(n.getOwner())) {
                player.sendStatusMessage(new TextComponentTranslation("chaosshard.core.node.foreign"), true);
            } else if (!net.awake()) {
                player.sendStatusMessage(Breach.grimoire("chaosshard.core.node.asleep"), true);
            } else {
                String where = n instanceof TileNetSprout ? (n.onLand() ? "chaosshard.core.node.land" : "chaosshard.core.node.outside") : "";
                player.sendStatusMessage(new TextComponentTranslation("chaosshard.core.node.status", net.energy, net.capacity(),
                        where.isEmpty() ? "" : new TextComponentTranslation(where, net.outsideRate())), true);
            }
        }
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add("§7" + net.minecraft.client.resources.I18n.format(getTranslationKey() + ".desc"));
        long e = energyOf(stack);
        if (e > 0) {
            tooltip.add("§d" + net.minecraft.client.resources.I18n.format("chaosshard.core.cocoon.carry", e));
        }
    }
}
