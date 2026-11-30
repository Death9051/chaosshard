package ru.death.chaosshard.core;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import ru.death.chaosshard.ChaosConfig;

import javax.annotation.Nullable;
import java.util.List;

/** Желудок. ПКМ предметом — скормить (с Shift — всю стопку), пустой рукой — сколько жижи и что внутри. */
public class BlockStomach extends Block {

    public static final PropertyBool FED = PropertyBool.create("fed");

    public BlockStomach() {
        super(Material.GOURD);
        setDefaultState(blockState.getBaseState().withProperty(FED, false));
        setSoundType(SoundType.SLIME);
        setHardness(1.5F);
        setResistance(5.0F);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FED, meta == 1);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FED) ? 1 : 0;
    }

    @Override
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(FED) ? 6 : 1;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileStomach();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                    EnumFacing facing, float hitX, float hitY, float hitZ) {
        TileEntity te = world.getTileEntity(pos);
        if (!(te instanceof TileStomach)) {
            return false;
        }
        TileStomach t = (TileStomach) te;
        ItemStack held = player.getHeldItem(hand);
        if (held.isEmpty()) {
            if (hand != EnumHand.MAIN_HAND) {
                return false;
            }
            if (!world.isRemote) {
                player.sendStatusMessage(new TextComponentTranslation("chaosshard.stomach.status", t.juice(),
                        ChaosConfig.core.stomachCapacity, t.stored()), true);
            }
            return true;
        }
        if (Stomachs.value(held) <= 0) {
            if (!world.isRemote && hand == EnumHand.MAIN_HAND) {
                player.sendStatusMessage(new TextComponentTranslation("chaosshard.stomach.refuse"), true);
            }
            return false;
        }
        if (!world.isRemote) {
            ItemStack one = player.isSneaking() ? held : held.splitStack(1);
            ItemStack left = t.insert(one.copy());
            if (player.isSneaking()) {
                player.setHeldItem(hand, left);
            } else if (!left.isEmpty()) {
                held.grow(1);
            }
            world.playSound(null, pos, net.minecraft.init.SoundEvents.ENTITY_GENERIC_EAT, net.minecraft.util.SoundCategory.BLOCKS, 0.6F, 0.7F);
        }
        return true;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileStomach) {
            TileStomach t = (TileStomach) te;
            for (int i = 0; i < TileStomach.SLOTS; i++) {
                net.minecraft.inventory.InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), t.inv.getStackInSlot(i));
            }
            Stomachs.remove(world, pos);
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(net.minecraft.util.text.TextFormatting.GRAY + net.minecraft.client.resources.I18n.format("tile.chaosshard.stomach.desc"));
    }
}
