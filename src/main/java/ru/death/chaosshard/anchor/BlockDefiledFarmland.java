package ru.death.chaosshard.anchor;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFarmland;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.EnumPlantType;
import net.minecraftforge.common.IPlantable;

import java.util.Random;

/**
 * Осквернённая пашня: мотыга по скверной траве или земле. Воды не нужно — её питает Скверна, она всегда влажная.
 * Вытоптали или накрыли блоком — снова скверная земля (а не обычная).
 */
public class BlockDefiledFarmland extends BlockFarmland {

    public BlockDefiledFarmland() {
        setHardness(0.6F);
        setSoundType(SoundType.GROUND);
        setLightOpacity(255);
        setDefaultState(blockState.getBaseState().withProperty(MOISTURE, 7));
    }

    /** Скверная земля Defiled Lands (без мода — обычная). */
    public static IBlockState dirt() {
        Block b = Block.getBlockFromName("defiledlands:dirt_defiled");
        return b != null ? b.getDefaultState() : Blocks.DIRT.getDefaultState();
    }

    static void toDirt(World w, BlockPos pos) {
        w.setBlockState(pos, dirt());
        net.minecraft.util.math.AxisAlignedBB box = FULL_BLOCK_AABB.offset(pos);
        for (Entity e : w.getEntitiesWithinAABBExcludingEntity(null, box)) {
            double off = Math.min(box.maxY - box.minY, box.maxY - e.getEntityBoundingBox().minY);
            e.setPositionAndUpdate(e.posX, e.posY + off + 0.001, e.posZ);
        }
    }

    private static boolean covered(World w, BlockPos pos) {
        return w.getBlockState(pos.up()).getMaterial().isSolid();
    }

    @Override
    public void updateTick(World w, BlockPos pos, IBlockState state, Random rand) {
        if (covered(w, pos)) {
            toDirt(w, pos);
        } else if (state.getValue(MOISTURE) < 7) {
            w.setBlockState(pos, state.withProperty(MOISTURE, 7), 2);
        }
    }

    @Override
    public void onFallenUpon(World w, BlockPos pos, Entity e, float fallDistance) {
        if (!w.isRemote && e.canTrample(w, this, pos, fallDistance)) {
            toDirt(w, pos);
        }
        e.fall(fallDistance, 1.0F);
    }

    @Override
    public void neighborChanged(IBlockState state, World w, BlockPos pos, Block blockIn, BlockPos fromPos) {
        if (covered(w, pos)) {
            toDirt(w, pos);
        }
    }

    @Override
    public void onBlockAdded(World w, BlockPos pos, IBlockState state) {
        if (covered(w, pos)) {
            toDirt(w, pos);
        }
    }

    @Override
    public boolean canSustainPlant(IBlockState state, IBlockAccess w, BlockPos pos, EnumFacing direction, IPlantable plantable) {
        EnumPlantType t = plantable.getPlantType(w, pos.offset(direction));
        return t == EnumPlantType.Crop || t == EnumPlantType.Plains;
    }

    @Override
    public boolean isFertile(World w, BlockPos pos) {
        return true;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Item.getItemFromBlock(dirt().getBlock());
    }

    @Override
    public ItemStack getItem(World w, BlockPos pos, IBlockState state) {
        return new ItemStack(this);
    }
}
