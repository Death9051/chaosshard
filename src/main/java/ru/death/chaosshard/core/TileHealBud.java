package ru.death.chaosshard.core;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import ru.death.chaosshard.ChaosConfig;
import ru.death.chaosshard.init.ModBlocks;

import java.util.UUID;

/**
 * Целебный бутон: растёт на скверне (бутон → раскрывается → цветёт → в полном цвету) и лечит своих вокруг:
 * хозяина, его слуг и зверей, приручённых им существ и других игроков. Чем больше раскрылся, тем шире и сильнее.
 */
public class TileHealBud extends TileEntity implements ITickable {

    UUID owner;
    float speed = 1F;
    double progress;
    private int age;

    public void plant(UUID owner, float speed) {
        this.owner = owner;
        this.speed = speed;
        markDirty();
    }

    public double progress() {
        return progress;
    }

    public UUID getOwner() {
        return owner;
    }

    public int stage() {
        IBlockState s = world.getBlockState(pos);
        return s.getBlock() == ModBlocks.HEAL_BUD ? s.getValue(BlockHealBud.AGE) : 0;
    }

    public static int radius(int stage) {
        int[] r = ChaosConfig.core.budRadius;
        return stage <= 0 ? 0 : r[Math.min(stage, r.length) - 1];
    }

    public static float heal(int stage) {
        double[] h = ChaosConfig.core.budHeal;
        return stage <= 0 ? 0 : (float) h[Math.min(stage, h.length) - 1];
    }

    /** Раскрыться на ступень. false — уже в полном цвету. */
    public boolean growStage() {
        int st = stage();
        if (st >= 3) {
            return false;
        }
        world.setBlockState(pos, world.getBlockState(pos).withProperty(BlockHealBud.AGE, st + 1), 3);
        if (world instanceof WorldServer) {
            ((WorldServer) world).spawnParticle(EnumParticleTypes.SPELL_WITCH, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5,
                    8, 0.3, 0.3, 0.3, 0.0);
        }
        return true;
    }

    /** Подлечить своих вокруг. Вернёт, скольких. */
    public int pulse() {
        int st = stage();
        int r = radius(st);
        float h = heal(st);
        if (r <= 0 || h <= 0) {
            return 0;
        }
        int n = 0;
        for (EntityLivingBase e : world.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(pos).grow(r),
                x -> x.isEntityAlive() && x.getHealth() < x.getMaxHealth())) {
            if (e.getDistanceSq(pos) > (r + 0.5) * (r + 0.5)) {
                continue;
            }
            boolean mine = e instanceof net.minecraft.entity.player.EntityPlayer
                    || owner != null && ru.death.chaosshard.spell.SpellCaster.friend(owner, e);
            if (!mine) {
                continue;
            }
            e.heal(h);
            n++;
            if (world instanceof WorldServer) {
                ((WorldServer) world).spawnParticle(EnumParticleTypes.HEART, e.posX, e.posY + e.height + 0.3, e.posZ, 1, 0.2, 0.1, 0.2, 0.0);
            }
        }
        return n;
    }

    @Override
    public void update() {
        if (world.isRemote) {
            return;
        }
        age++;
        if (age % 20 == 0 && stage() < 3 && TileZhilodrev.soil(world.getBlockState(pos.down()).getBlock())) {
            progress += 20 * speed * Stomachs.boost(world, pos);
            if (progress >= ChaosConfig.core.budGrowTicks / 3.0) {
                progress = 0;
                growStage();
            }
            markDirty();
        }
        if (age % ChaosConfig.core.budInterval == 0) {
            pulse();
        }
    }

    @Override
    public boolean shouldRefresh(World w, BlockPos p, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (owner != null) {
            tag.setUniqueId("Owner", owner);
        }
        tag.setFloat("Speed", speed);
        tag.setDouble("Progress", progress);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        owner = tag.hasUniqueId("Owner") ? tag.getUniqueId("Owner") : null;
        speed = tag.hasKey("Speed") ? tag.getFloat("Speed") : 1F;
        progress = tag.getDouble("Progress");
    }
}
