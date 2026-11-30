package ru.death.chaosshard.core;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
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
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** Целебный бутон: сажается на скверну, раскрывается в три ступени и лечит своих вокруг. */
public class BlockHealBud extends Block {

    public static final PropertyInteger AGE = PropertyInteger.create("age", 0, 3);
    private static final AxisAlignedBB[] BOX = {
            new AxisAlignedBB(0.3, 0, 0.3, 0.7, 0.5, 0.7),
            new AxisAlignedBB(0.2, 0, 0.2, 0.8, 0.7, 0.8),
            new AxisAlignedBB(0.15, 0, 0.15, 0.85, 0.85, 0.85),
            new AxisAlignedBB(0.1, 0, 0.1, 0.9, 0.95, 0.9)};

    public BlockHealBud() {
        super(Material.PLANTS);
        setDefaultState(blockState.getBaseState().withProperty(AGE, 0));
        setSoundType(SoundType.PLANT);
        setHardness(0.0F);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, AGE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(AGE, Math.min(3, meta));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(AGE);
    }

    @Override
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        return 3 + state.getValue(AGE) * 3;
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
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return BOX[state.getValue(AGE)];
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos) && TileZhilodrev.soil(world.getBlockState(pos.down()).getBlock());
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        if (!world.isRemote && !TileZhilodrev.soil(world.getBlockState(pos.down()).getBlock())) {
            dropBlockAsItem(world, pos, state, 0);
            world.setBlockToAir(pos);
        }
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileHealBud();
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        TileEntity te = world.getTileEntity(pos);
        if (!world.isRemote && te instanceof TileHealBud) {
            ((TileHealBud) te).plant(placer instanceof EntityPlayer ? placer.getUniqueID() : null, 0.8F + world.rand.nextFloat() * 0.45F);
        }
    }

    @Override
    public int damageDropped(IBlockState state) {
        return 0;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                    EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (hand != EnumHand.MAIN_HAND || !player.getHeldItem(hand).isEmpty()) {
            return false;
        }
        if (!world.isRemote) {
            int st = state.getValue(AGE);
            if (!TileZhilodrev.soil(world.getBlockState(pos.down()).getBlock())) {
                player.sendStatusMessage(new TextComponentTranslation("chaosshard.bud.soil"), true);
            } else if (st == 0) {
                player.sendStatusMessage(new TextComponentTranslation("chaosshard.bud.closed"), true);
            } else {
                player.sendStatusMessage(new TextComponentTranslation("chaosshard.bud.status." + st, TileHealBud.radius(st),
                        TileHealBud.heal(st) % 1 == 0 ? Integer.toString((int) TileHealBud.heal(st)) : String.format(java.util.Locale.ROOT, "%.1f", TileHealBud.heal(st))), true);
            }
        }
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(net.minecraft.util.text.TextFormatting.GRAY + net.minecraft.client.resources.I18n.format("tile.chaosshard.heal_bud.desc"));
    }
}
