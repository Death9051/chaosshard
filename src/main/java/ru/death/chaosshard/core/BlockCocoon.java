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
 * Кокон в виде брюшка-мешка: хитиновые рёбра, между ними прозрачная мембрана, внутри тёмная масса.
 * Чем полнее сеть, тем ярче мембрана и сильнее свет (FILL 0..4, Кокон обновляет сам раз в пару секунд).
 */
public class BlockCocoon extends BlockNetNode {

    public static final PropertyInteger FILL = PropertyInteger.create("fill", 0, 4);

    public BlockCocoon() {
        super(Kind.COCOON);
        setDefaultState(blockState.getBaseState().withProperty(FILL, 0));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FILL);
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
        return face == EnumFacing.DOWN ? BlockFaceShape.SOLID : BlockFaceShape.UNDEFINED;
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
