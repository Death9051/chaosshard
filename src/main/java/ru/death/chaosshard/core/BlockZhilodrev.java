package ru.death.chaosshard.core;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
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
import ru.death.chaosshard.breach.Breach;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Жилодрев: пока не вырос — Росток (сажается только на скверну), потом — Сердцевина у основания ствола.
 * Один блок с двумя видами, чтобы при росте не терялась память дерева.
 */
public class BlockZhilodrev extends Block {

    public static final PropertyBool GROWN = PropertyBool.create("grown");
    private static final AxisAlignedBB SPROUT_BOX = new AxisAlignedBB(0.2, 0, 0.2, 0.8, 0.75, 0.8);

    public BlockZhilodrev() {
        super(Material.WOOD);
        setDefaultState(blockState.getBaseState().withProperty(GROWN, false));
        setSoundType(SoundType.WOOD);
        setHardness(2.5F);
        setResistance(10.0F);
        setLightLevel(0.3F);
        setHarvestLevel("axe", 0);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, GROWN);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(GROWN, meta == 1);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(GROWN) ? 1 : 0;
    }

    @Override
    public float getBlockHardness(IBlockState state, World world, BlockPos pos) {
        return state.getValue(GROWN) ? 2.5F : 0.0F;
    }

    @Override
    public SoundType getSoundType(IBlockState state, World world, BlockPos pos, @Nullable Entity entity) {
        return state.getValue(GROWN) ? SoundType.WOOD : SoundType.PLANT;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return state.getValue(GROWN);
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return state.getValue(GROWN);
    }

    @Override
    public int getLightOpacity(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(GROWN) ? 255 : 0;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return state.getValue(GROWN) ? FULL_BLOCK_AABB : SPROUT_BOX;
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(GROWN) ? FULL_BLOCK_AABB : NULL_AABB;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return state.getValue(GROWN) ? BlockFaceShape.SOLID : BlockFaceShape.UNDEFINED;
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
        if (!world.isRemote && !state.getValue(GROWN) && !TileZhilodrev.soil(world.getBlockState(pos.down()).getBlock())) {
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
        return new TileZhilodrev();
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        if (world.isRemote) {
            return;
        }
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileZhilodrev) {
            float speed = 0.8F + world.rand.nextFloat() * 0.45F;
            ((TileZhilodrev) te).plant(placer instanceof EntityPlayer ? placer.getUniqueID() : null, world.rand.nextLong(), speed);
        }
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            TileEntity te = world.getTileEntity(pos);
            if (te instanceof TileZhilodrev) {
                ((TileZhilodrev) te).wither();
                ((TileZhilodrev) te).unregister();
            }
        }
        super.breakBlock(world, pos, state);
    }

    /** И Росток, и Сердцевина возвращаются Ростком: дерево можно пересадить, но расти оно будет заново. */
    @Override
    public Item getItemDropped(IBlockState state, java.util.Random rand, int fortune) {
        return Item.getItemFromBlock(this);
    }

    @Override
    public int damageDropped(IBlockState state) {
        return 0;
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, net.minecraft.util.math.RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
        return new ItemStack(this);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                    EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (hand != EnumHand.MAIN_HAND || !player.getHeldItem(hand).isEmpty()) {
            return false;
        }
        if (!world.isRemote) {
            TileEntity te = world.getTileEntity(pos);
            if (!(te instanceof TileZhilodrev)) {
                return true;
            }
            TileZhilodrev t = (TileZhilodrev) te;
            CoreNet.Net net = t.net();
            if (t.getOwner() != null && !player.getUniqueID().equals(t.getOwner())) {
                player.sendStatusMessage(new TextComponentTranslation("chaosshard.core.node.foreign"), true);
            } else if (!t.onSoil()) {
                player.sendStatusMessage(new TextComponentTranslation("chaosshard.tree.soil"), true);
            } else if (!state.getValue(GROWN) || !t.grown()) {
                player.sendStatusMessage(new TextComponentTranslation("chaosshard.tree.growing", t.percent(), t.leaves(), t.logs()), true);
            } else if (net == null || !net.awake()) {
                player.sendStatusMessage(Breach.grimoire("chaosshard.core.node.asleep"), true);
            } else {
                player.sendStatusMessage(new TextComponentTranslation("chaosshard.tree.status", t.leaves(), t.rate(), t.logs(), t.capacity()), true);
            }
        }
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(net.minecraft.util.text.TextFormatting.GRAY + net.minecraft.client.resources.I18n.format("tile.chaosshard.zhilodrev.desc"));
    }
}
