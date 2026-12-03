package ru.death.chaosshard.core;

import com.google.common.base.Optional;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityOwnable;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import ru.death.chaosshard.ChaosConfig;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Искрорун — овца, переделанная Хаосом. Щиплет скверный дёрн и скверную флору и копит в руне заряд;
 * набрав полный, отдаёт его в сеть Ядра хозяина разом, с громким разрядом, который бьёт чужих тварей рядом.
 * Жижа Желудка поблизости ускоряет восстановление: щиплет чаще.
 */
public class EntitySparkSheep extends EntitySheep implements IEntityOwnable {

    private static final DataParameter<Integer> CHARGE = EntityDataManager.createKey(EntitySparkSheep.class, DataSerializers.VARINT);
    private static final DataParameter<Integer> STAGE = EntityDataManager.createKey(EntitySparkSheep.class, DataSerializers.VARINT);
    private static final DataParameter<Optional<UUID>> OWNER = EntityDataManager.createKey(EntitySparkSheep.class, DataSerializers.OPTIONAL_UNIQUE_ID);

    private int grazeTimer = 40;
    private int eatTicks;
    private BlockPos eating;
    /** Сколько полных разрядов отдал: от них он обрастает. */
    private int blasts;

    public EntitySparkSheep(World world) {
        super(world);
        setFleeceColor(EnumDyeColor.PURPLE);
        applySize();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(CHARGE, 0);
        dataManager.register(STAGE, 0);
        dataManager.register(OWNER, Optional.absent());
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(16.0D);
    }

    /** Полный заряд чистого (необросшего) Искроруна. */
    public static int max() {
        return ChaosConfig.core.sheepCharge;
    }

    /** Стадия обрастания: 0 — чистый, 1 — пробиваются наросты, 2 — обросший, 3 — в панцире наростов. */
    public int stage() {
        return dataManager.get(STAGE);
    }

    public int blasts() {
        return blasts;
    }

    private static double at(double[] a, int i) {
        return a.length == 0 ? 1 : a[Math.max(0, Math.min(a.length - 1, i))];
    }

    /** Полный заряд на нынешней стадии. */
    public int cap() {
        return (int) Math.round(max() * at(ChaosConfig.core.sheepStageCharge, stage()));
    }

    /** Сколько разрядов нужно до следующей стадии (0 — дальше расти некуда). */
    public int toNext() {
        int[] t = ChaosConfig.core.sheepStageBlasts;
        int st = stage();
        return st >= 3 || st >= t.length ? 0 : Math.max(0, t[st] - blasts);
    }

    /** Размер на стадиях 0..3: с каждой стадией крупнее. */
    public static final float[] SCALE = {0.75F, 1.0F, 1.3F, 1.6F};

    public float scale() {
        return SCALE[Math.max(0, Math.min(3, stage()))];
    }

    private void applySize() {
        // EntityAgeable запоминает взрослый размер в setSize, а применяет его setScale (ягнёнок вдвое меньше)
        setSize(0.85F * scale(), 0.75F * scale());
        setScale(isChild() ? 0.5F : 1F);
    }

    @Override
    public void notifyDataManagerChange(DataParameter<?> key) {
        super.notifyDataManagerChange(key);
        if (STAGE.equals(key)) {
            applySize();
        }
    }

    @Override
    public void setScaleForAge(boolean child) {
        applySize();
    }

    @Override
    public boolean isShearable(net.minecraft.item.ItemStack item, net.minecraft.world.IBlockAccess world, BlockPos pos) {
        return false;
    }

    @Nullable
    @Override
    protected net.minecraft.util.ResourceLocation getLootTable() {
        return null;
    }

    /** Поставить стадию: здоровье и прочее по ней. */
    public void setStage(int st) {
        st = Math.max(0, Math.min(3, st));
        dataManager.set(STAGE, st);
        applySize();
        double hp = at(ChaosConfig.core.sheepStageHealth, st);
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(hp);
    }

    /** Разряд засчитан: обрасти, если набралось. */
    void grow() {
        blasts++;
        int[] t = ChaosConfig.core.sheepStageBlasts;
        int st = stage();
        if (st < 3 && st < t.length && blasts >= t[st]) {
            setStage(st + 1);
            heal(getMaxHealth());
            if (world instanceof WorldServer) {
                ((WorldServer) world).spawnParticle(EnumParticleTypes.SPELL_WITCH, posX, posY + 0.8, posZ, 50, 0.6, 0.6, 0.6, 0.1);
            }
            world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_ZOMBIE_VILLAGER_CURE, SoundCategory.NEUTRAL, 0.5F, 0.6F);
        }
    }

    public int charge() {
        return dataManager.get(CHARGE);
    }

    public void setCharge(int c) {
        dataManager.set(CHARGE, Math.max(0, Math.min(cap(), c)));
    }

    /** Насколько полон заряд, 0..1 (для отрисовки). */
    public float fraction() {
        return cap() <= 0 ? 0 : charge() / (float) cap();
    }

    @Nullable
    @Override
    public UUID getOwnerId() {
        return dataManager.get(OWNER).orNull();
    }

    public void setOwnerId(@Nullable UUID id) {
        dataManager.set(OWNER, Optional.fromNullable(id));
    }

    @Nullable
    @Override
    public Entity getOwner() {
        UUID id = getOwnerId();
        return id == null ? null : world.getPlayerEntityByUUID(id);
    }

    /** Сколько заряда даёт блок, если его можно сщипать. 0 — нельзя. */
    public static int value(IBlockState s) {
        Block b = s.getBlock();
        if (b.getRegistryName() == null) {
            return 0;
        }
        String id = b.getRegistryName().toString();
        if ("defiledlands:grass_defiled".equals(id)) {
            return ChaosConfig.core.sheepGrass;
        }
        if (!id.contains("sapling") && ru.death.chaosshard.anchor.Corruption.floraBlocks().contains(b)) {
            return ChaosConfig.core.sheepFlora;
        }
        return 0;
    }

    /** Найти, что сщипать: флору у ног, иначе дёрн под ногами. */
    @Nullable
    public BlockPos target() {
        BlockPos at = new BlockPos(posX, posY, posZ);
        if (value(world.getBlockState(at)) > 0) {
            return at;
        }
        return value(world.getBlockState(at.down())) > 0 ? at.down() : null;
    }

    /** Сщипать блок: флора исчезает, дёрн становится скверной землёй. Вернёт полученный заряд. */
    public int graze(BlockPos p) {
        IBlockState s = world.getBlockState(p);
        int v = value(s);
        if (v <= 0) {
            return 0;
        }
        world.playEvent(2001, p, Block.getStateId(s));
        if ("defiledlands:grass_defiled".equals(String.valueOf(s.getBlock().getRegistryName()))) {
            Block dirt = Block.getBlockFromName("defiledlands:dirt_defiled");
            world.setBlockState(p, dirt != null ? dirt.getDefaultState() : net.minecraft.init.Blocks.DIRT.getDefaultState(), 2);
        } else {
            world.setBlockToAir(p);
        }
        setCharge(charge() + v);
        eatGrassBonus();
        return v;
    }

    /** Через сколько тиков щипать снова: Желудок рядом сокращает ожидание (и тратит жижу). */
    public int grazeDelay() {
        return (int) Math.max(5, ChaosConfig.core.sheepGrazeTicks / at(ChaosConfig.core.sheepStageGraze, stage())
                / Stomachs.boost(world, getPosition()));
    }

    /** Разряд: весь заряд разом в сеть хозяина. false — сеть спит, полна или хозяина нет. */
    public boolean discharge() {
        UUID owner = getOwnerId();
        CoreNet.Net n = owner == null ? null : CoreNet.of(world, owner);
        if (n == null || !n.awake()) {
            return false;
        }
        long got = n.put(charge(), false);
        if (got <= 0) {
            return false;
        }
        setCharge((int) (charge() - got));
        CoreNet.get(world).markDirty();
        if (charge() == 0) {
            grow();
        }
        if (world instanceof WorldServer) {
            WorldServer ws = (WorldServer) world;
            ws.spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, posX, posY + 0.7, posZ, 1, 0, 0, 0, 0.0);
            ws.spawnParticle(EnumParticleTypes.SPELL_WITCH, posX, posY + 0.7, posZ, 40, 0.8, 0.6, 0.8, 0.2);
        }
        world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.NEUTRAL, 0.7F, 1.5F);
        world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_LIGHTNING_THUNDER, SoundCategory.NEUTRAL, 0.3F, 1.8F);
        float dmg = (float) (ChaosConfig.core.sheepBlastDamage * at(ChaosConfig.core.sheepStageDamage, stage()));
        if (dmg > 0) {
            for (EntityLivingBase e : world.getEntitiesWithinAABB(EntityLivingBase.class, getEntityBoundingBox().grow(4 + stage()),
                    x -> x != this && x.isEntityAlive() && x instanceof IMob && !(owner != null && ru.death.chaosshard.spell.SpellCaster.friend(owner, x)))) {
                e.attackEntityFrom(DamageSource.causeMobDamage(this).setMagicDamage(), dmg);
            }
        }
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (world.isRemote) {
            return;
        }
        if (eatTicks > 0) {
            getNavigator().clearPath();
            if (--eatTicks == 4 && eating != null) {
                graze(eating);
                eating = null;
            }
            return;
        }
        if (ticksExisted % 200 == 0 && stage() >= 3 && getOwner() instanceof net.minecraft.entity.player.EntityPlayerMP) {
            ru.death.chaosshard.quest.Milestones.grant((net.minecraft.entity.player.EntityPlayerMP) getOwner(), "spark_sheep_grown");
        }
        if (charge() >= cap()) {
            if (ticksExisted % 20 == 0) {
                discharge();
            }
            return;
        }
        if (--grazeTimer <= 0) {
            BlockPos t = target();
            grazeTimer = t == null ? 20 : grazeDelay();
            if (t != null) {
                eating = t;
                eatTicks = 40;
                world.setEntityState(this, (byte) 10);
            }
        }
    }

    @Override
    public boolean processInteract(EntityPlayer player, EnumHand hand) {
        if (hand == EnumHand.MAIN_HAND && player.getHeldItem(hand).isEmpty()) {
            if (!world.isRemote) {
                int next = toNext();
                player.sendStatusMessage(new TextComponentTranslation(next > 0 ? "chaosshard.spark_sheep.status" : "chaosshard.spark_sheep.status_max",
                        new TextComponentTranslation("chaosshard.spark_sheep.stage." + stage()), charge(), cap(), next), true);
            }
            return true;
        }
        return super.processInteract(player, hand);
    }

    @Override
    public EntitySheep createChild(EntityAgeable other) {
        EntitySparkSheep c = new EntitySparkSheep(world);
        c.setOwnerId(getOwnerId());
        return c;
    }

    /** Превратить обычную овцу в Искроруна для игрока. */
    public static EntitySparkSheep convert(EntitySheep sheep, EntityPlayer owner) {
        EntitySparkSheep s = new EntitySparkSheep(sheep.world);
        s.copyLocationAndAnglesFrom(sheep);
        s.setGrowingAge(sheep.getGrowingAge());
        s.setOwnerId(owner.getUniqueID());
        if (sheep.hasCustomName()) {
            s.setCustomNameTag(sheep.getCustomNameTag());
        }
        s.enablePersistence();
        sheep.world.spawnEntity(s);
        sheep.setDead();
        if (owner instanceof net.minecraft.entity.player.EntityPlayerMP) {
            ru.death.chaosshard.quest.Milestones.grant((net.minecraft.entity.player.EntityPlayerMP) owner, "spark_sheep");
        }
        if (sheep.world instanceof WorldServer) {
            ((WorldServer) sheep.world).spawnParticle(EnumParticleTypes.SPELL_WITCH, s.posX, s.posY + 0.6, s.posZ, 30, 0.4, 0.4, 0.4, 0.1);
        }
        sheep.world.playSound(null, s.posX, s.posY, s.posZ, SoundEvents.ENTITY_ZOMBIE_VILLAGER_CONVERTED, SoundCategory.NEUTRAL, 0.6F, 1.4F);
        return s;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("Charge", charge());
        tag.setInteger("Stage", stage());
        tag.setInteger("Blasts", blasts);
        if (getOwnerId() != null) {
            tag.setUniqueId("Owner", getOwnerId());
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setStage(tag.getInteger("Stage"));
        blasts = tag.getInteger("Blasts");
        setCharge(tag.getInteger("Charge"));
        setOwnerId(tag.hasUniqueId("Owner") ? tag.getUniqueId("Owner") : null);
    }
}
