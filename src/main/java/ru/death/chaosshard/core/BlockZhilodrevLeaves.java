package ru.death.chaosshard.core;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import ru.death.chaosshard.ChaosConfig;
import ru.death.chaosshard.init.ModBlocks;

/** Листва Жилодрева: даёт энергию. Не опадает; срезанная отрастает. Изредка роняет Росток. */
public class BlockZhilodrevLeaves extends Block {

    public BlockZhilodrevLeaves() {
        super(Material.LEAVES);
        setSoundType(SoundType.PLANT);
        setHardness(0.4F);
        setLightOpacity(1);
        setLightLevel(0.45F);
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT_MIPPED;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return world.getBlockState(pos.offset(side)).getBlock() != this && super.shouldSideBeRendered(state, world, pos, side);
    }

    @Override
    public boolean isLeaves(IBlockState state, IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        java.util.Random r = world instanceof net.minecraft.world.World ? ((net.minecraft.world.World) world).rand : RANDOM;
        if (r.nextDouble() < ChaosConfig.core.treeSproutChance) {
            drops.add(new ItemStack(ModBlocks.ZHILODREV));
        }
    }
}
