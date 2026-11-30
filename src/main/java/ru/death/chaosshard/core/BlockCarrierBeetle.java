package ru.death.chaosshard.core;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** Жук-переносчик: ставится на грань сундука или машины (FACING — от инвентаря наружу). ПКМ — окно жука. */
public class BlockCarrierBeetle extends Block {

    public static final PropertyDirection FACING = PropertyDirection.create("facing");
    private static final double T = 4 / 16.0;
    private static final AxisAlignedBB[] BOX = {
            new AxisAlignedBB(0.15, 1 - T, 0.15, 0.85, 1, 0.85),   // DOWN: сидит под блоком
            new AxisAlignedBB(0.15, 0, 0.15, 0.85, T, 0.85),       // UP: сидит на блоке
            new AxisAlignedBB(0.15, 0.15, 1 - T, 0.85, 0.85, 1),   // NORTH
            new AxisAlignedBB(0.15, 0.15, 0, 0.85, 0.85, T),       // SOUTH
            new AxisAlignedBB(1 - T, 0.15, 0.15, 1, 0.85, 0.85),   // WEST
            new AxisAlignedBB(0, 0.15, 0.15, T, 0.85, 0.85)        // EAST
    };

    public BlockCarrierBeetle() {
        super(Material.GOURD);
        setHardness(0.5F);
        setSoundType(SoundType.SLIME);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.UP));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, EnumFacing.byIndex(meta & 7));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer) {
        return getDefaultState().withProperty(FACING, facing);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return BOX[state.getValue(FACING).getIndex()];
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileCarrierBeetle();
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        if (!world.isRemote && placer instanceof EntityPlayer) {
            TileEntity te = world.getTileEntity(pos);
            if (te instanceof TileCarrierBeetle) {
                ((TileCarrierBeetle) te).setOwner(placer.getUniqueID());
            }
        }
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            TileEntity te = world.getTileEntity(pos);
            if (te instanceof TileCarrierBeetle) {
                ((TileCarrierBeetle) te).unregister();
            }
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                    EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (hand != EnumHand.MAIN_HAND) {
            return false;
        }
        if (!world.isRemote) {
            TileEntity te = world.getTileEntity(pos);
            if (te instanceof TileCarrierBeetle && ((TileCarrierBeetle) te).getOwner() != null
                    && !player.getUniqueID().equals(((TileCarrierBeetle) te).getOwner())) {
                player.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation("chaosshard.core.node.foreign"), true);
                return true;
            }
            player.openGui(ru.death.chaosshard.ChaosShard.INSTANCE, ru.death.chaosshard.heart.HeartGuiHandler.BEETLE, world,
                    pos.getX(), pos.getY(), pos.getZ());
        }
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add("§7" + net.minecraft.client.resources.I18n.format("tile.chaosshard.carrier_beetle.desc"));
    }
}
