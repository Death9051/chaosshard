package ru.death.chaosshard.anchor;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** Кровосток: ставится на земле Якоря Жатвы рядом с пьедесталами. ПКМ пустой рукой — сколько крови и куда она идёт. */
public class BlockBloodDrain extends Block {

    public BlockBloodDrain() {
        super(Material.ROCK);
        setSoundType(SoundType.STONE);
        setHardness(2.5F);
        setResistance(10F);
        setHarvestLevel("pickaxe", 0);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileBloodDrain();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                    EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (hand != EnumHand.MAIN_HAND || !player.getHeldItem(hand).isEmpty()) {
            return false;
        }
        if (!world.isRemote) {
            TileEntity te = world.getTileEntity(pos);
            if (!(te instanceof TileBloodDrain)) {
                return true;
            }
            TileBloodDrain d = (TileBloodDrain) te;
            TileAnchor a = TileAnchor.covering(world, pos);
            String key = BloodDrains.blood() == null ? "chaosshard.blood_drain.no_evilcraft"
                    : a == null || a.getSpec() != AnchorSpec.HARVEST ? "chaosshard.blood_drain.no_field" : "chaosshard.blood_drain.status";
            player.sendStatusMessage(new TextComponentTranslation(key, d.amount(), d.capacity()), true);
        }
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(net.minecraft.util.text.TextFormatting.GRAY + net.minecraft.client.resources.I18n.format("tile.chaosshard.blood_drain.desc"));
    }
}
