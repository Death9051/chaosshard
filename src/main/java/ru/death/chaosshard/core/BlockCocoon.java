package ru.death.chaosshard.core;

import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Кокон: небольшой округлый мешок с хитиновым ободом, мембрана как чуть мутное стекло, внутри пульсирует ядро.
 * Чем полнее сеть, тем ярче мембрана и сильнее свет (FILL 0..4, Кокон обновляет сам раз в пару секунд).
 */
public class BlockCocoon extends BlockNetNode {

    public static final PropertyInteger FILL = PropertyInteger.create("fill", 0, 4);
    /** Стык с соседним Коконом: по сторонам и сверху (нижний Кокон тянет трубку к верхнему). */
    public static final net.minecraft.block.properties.PropertyBool NORTH = net.minecraft.block.properties.PropertyBool.create("north");
    public static final net.minecraft.block.properties.PropertyBool EAST = net.minecraft.block.properties.PropertyBool.create("east");
    public static final net.minecraft.block.properties.PropertyBool SOUTH = net.minecraft.block.properties.PropertyBool.create("south");
    public static final net.minecraft.block.properties.PropertyBool WEST = net.minecraft.block.properties.PropertyBool.create("west");
    public static final net.minecraft.block.properties.PropertyBool UP = net.minecraft.block.properties.PropertyBool.create("up");

    public BlockCocoon() {
        super(Kind.COCOON);
        setDefaultState(blockState.getBaseState().withProperty(FILL, 0).withProperty(NORTH, false).withProperty(EAST, false)
                .withProperty(SOUTH, false).withProperty(WEST, false).withProperty(UP, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FILL, NORTH, EAST, SOUTH, WEST, UP);
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.withProperty(NORTH, dock(world, pos, EnumFacing.NORTH)).withProperty(EAST, dock(world, pos, EnumFacing.EAST))
                .withProperty(SOUTH, dock(world, pos, EnumFacing.SOUTH)).withProperty(WEST, dock(world, pos, EnumFacing.WEST))
                .withProperty(UP, dock(world, pos, EnumFacing.UP));
    }

    private boolean dock(IBlockAccess world, BlockPos pos, EnumFacing f) {
        return world.getBlockState(pos.offset(f)).getBlock() == this;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FILL, Math.max(0, Math.min(4, meta)));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FILL);
    }

    @Override
    public int damageDropped(IBlockState state) {
        return 0;
    }

    @Override
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getBlock() == this ? 2 + state.getValue(FILL) * 3 : 0;
    }

    private static final net.minecraft.util.math.AxisAlignedBB BOX =
            new net.minecraft.util.math.AxisAlignedBB(2.8 / 16, 0, 2.8 / 16, 13.2 / 16, 12.0 / 16, 13.2 / 16);

    @Override
    public net.minecraft.util.math.AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return BOX;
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
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.TRANSLUCENT;
    }

    /** Ступень яркости по заполнению сети. */
    public static int fillOf(CoreNet.Net n) {
        if (n == null) {
            return 0;
        }
        long cap = n.capacity();
        return cap <= 0 ? 0 : (int) Math.max(0, Math.min(4, Math.round(4.0 * n.energy / cap)));
    }
}
