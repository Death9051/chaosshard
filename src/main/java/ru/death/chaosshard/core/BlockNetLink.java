package ru.death.chaosshard.core;

import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.energy.CapabilityEnergy;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Корень и Отросток: узел в середине блока и отводы к соседям, у которых есть энергия (машины, генераторы, провода).
 * На грани блока отвод кончается шляпкой: у Корня присоска, у Отростка бутон. Отводы только для вида и рамки,
 * работают Корень и Отросток как раньше, со всеми шестью сторонами.
 */
public class BlockNetLink extends BlockNetNode {

    public static final PropertyBool[] SIDE = new PropertyBool[6];

    static {
        for (EnumFacing f : EnumFacing.VALUES) {
            SIDE[f.getIndex()] = PropertyBool.create(f.getName());
        }
    }

    private static final AxisAlignedBB KNOT = new AxisAlignedBB(4.5 / 16, 4.5 / 16, 4.5 / 16, 11.5 / 16, 11.5 / 16, 11.5 / 16);
    /** Отвод со шляпкой к каждой стороне. */
    private static final AxisAlignedBB[] ARM = new AxisAlignedBB[6];

    static {
        double a = 3 / 16.0, b = 13 / 16.0, near = 5.5 / 16;
        ARM[EnumFacing.DOWN.getIndex()] = new AxisAlignedBB(a, 0, a, b, near, b);
        ARM[EnumFacing.UP.getIndex()] = new AxisAlignedBB(a, 1 - near, a, b, 1, b);
        ARM[EnumFacing.NORTH.getIndex()] = new AxisAlignedBB(a, a, 0, b, b, near);
        ARM[EnumFacing.SOUTH.getIndex()] = new AxisAlignedBB(a, a, 1 - near, b, b, 1);
        ARM[EnumFacing.WEST.getIndex()] = new AxisAlignedBB(0, a, a, near, b, b);
        ARM[EnumFacing.EAST.getIndex()] = new AxisAlignedBB(1 - near, a, a, 1, b, b);
    }

    public BlockNetLink(Kind kind) {
        super(kind);
        IBlockState s = blockState.getBaseState();
        for (PropertyBool p : SIDE) {
            s = s.withProperty(p, false);
        }
        setDefaultState(s);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, SIDE);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return 0;
    }

    /** Есть ли у соседа энергия с нашей стороны (Корни, Отростки, Коконы и Ядра сеть не трогает, к ним отвода нет). */
    public static boolean connects(IBlockAccess world, BlockPos pos, EnumFacing f) {
        TileEntity te;
        try {
            BlockPos at = pos.offset(f);
            te = world instanceof net.minecraft.world.ChunkCache
                    ? ((net.minecraft.world.ChunkCache) world).getTileEntity(at, net.minecraft.world.chunk.Chunk.EnumCreateEntityType.CHECK)
                    : world.getTileEntity(at);
        } catch (RuntimeException e) {
            return false;
        }
        if (te == null || te instanceof TileNetNode || te instanceof ru.death.chaosshard.lair.TileLair) {
            return false;
        }
        try {
            return te.hasCapability(CapabilityEnergy.ENERGY, f.getOpposite());
        } catch (RuntimeException e) {
            return false;
        }
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        for (EnumFacing f : EnumFacing.VALUES) {
            state = state.withProperty(SIDE[f.getIndex()], connects(world, pos, f));
        }
        return state;
    }

    /** Рамка: узел и все отводы. Без соседей с энергией отвод уходит вниз, как в модели. */
    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        AxisAlignedBB box = KNOT;
        boolean any = false;
        for (EnumFacing f : EnumFacing.VALUES) {
            if (connects(world, pos, f)) {
                box = box.union(ARM[f.getIndex()]);
                any = true;
            }
        }
        return any ? box : box.union(ARM[EnumFacing.DOWN.getIndex()]);
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB entityBox,
                                      List<AxisAlignedBB> out, @Nullable Entity entity, boolean actual) {
        addCollisionBoxToList(pos, entityBox, out, KNOT);
        boolean any = false;
        for (EnumFacing f : EnumFacing.VALUES) {
            if (connects(world, pos, f)) {
                addCollisionBoxToList(pos, entityBox, out, ARM[f.getIndex()]);
                any = true;
            }
        }
        if (!any) {
            addCollisionBoxToList(pos, entityBox, out, ARM[EnumFacing.DOWN.getIndex()]);
        }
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
}
