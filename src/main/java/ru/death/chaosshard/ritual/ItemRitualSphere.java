package ru.death.chaosshard.ritual;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import ru.death.chaosshard.anchor.TileAnchor;
import ru.death.chaosshard.breach.Breach;
import ru.death.chaosshard.init.ModBlocks;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Сфера ритуала: Чаша запечатывает в неё длительный ритуал. ПКМ по блоку — сфера встаёт и действует там.
 * Порыв Скверны срабатывает сразу, если рядом (до 48 блоков) есть Якорь.
 * NBT «Ticks» — сколько ещё осталось (у поднятой обратно сферы).
 */
public class ItemRitualSphere extends Item {

    public static final String TICKS = "Ticks";

    public ItemRitualSphere() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(16);
    }

    public static ItemStack of(Ritual r, int ticks) {
        ItemStack s = new ItemStack(ru.death.chaosshard.init.ModItems.RITUAL_SPHERE, 1, Math.max(0, r.sphereIndex()));
        if (ticks > 0 && ticks < r.duration) {
            NBTTagCompound t = new NBTTagCompound();
            t.setInteger(TICKS, ticks);
            s.setTagCompound(t);
        }
        return s;
    }

    public static final String RADIUS = "Radius";

    /** Сфера Расчистки на заданный радиус. */
    public static ItemStack clearing(int radius) {
        ItemStack s = of(Ritual.CLEARING, 0);
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger(RADIUS, radius);
        s.setTagCompound(t);
        return s;
    }

    public static int radius(ItemStack s) {
        return s.hasTagCompound() && s.getTagCompound().hasKey(RADIUS) ? s.getTagCompound().getInteger(RADIUS) : RitualEffects.clearingRadius(0);
    }

    public static int ticks(ItemStack s) {
        Ritual r = Ritual.sphere(s.getMetadata());
        return s.hasTagCompound() && s.getTagCompound().hasKey(TICKS) ? s.getTagCompound().getInteger(TICKS) : r.duration;
    }

    @Override
    public String getTranslationKey(ItemStack stack) {
        return "item.chaosshard.ritual_sphere." + Ritual.sphere(stack.getMetadata()).name().toLowerCase();
    }

    @Override
    public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
        if (isInCreativeTab(tab)) {
            for (Ritual r : Ritual.SPHERES) {
                items.add(new ItemStack(this, 1, r.sphereIndex()));
            }
        }
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing,
                                      float hitX, float hitY, float hitZ) {
        ItemStack stack = player.getHeldItem(hand);
        Ritual r = Ritual.sphere(stack.getMetadata());
        if (world.isRemote) {
            return EnumActionResult.SUCCESS;
        }
        if (r.duration <= 0) {
            // мгновенная сфера: действует там, где применили; не вышло — не тратится
            boolean ok = r == Ritual.CLEARING ? player instanceof EntityPlayerMP && Clearing.start((EntityPlayerMP) player, world, pos, radius(stack))
                    : player instanceof EntityPlayerMP && RitualEffects.use((EntityPlayerMP) player, world, pos, r);
            if (!ok) {
                return EnumActionResult.FAIL;
            }
            ((WorldServer) world).spawnParticle(EnumParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5,
                    40, 0.5, 0.5, 0.5, 0.05);
            world.playSound(null, pos, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.BLOCKS, 0.8F, 0.6F);
            if (!player.isCreative()) {
                stack.shrink(1);
            }
            return EnumActionResult.SUCCESS;
        }
        if (r == Ritual.PULL && placeBeetle(player, world, pos, facing, stack)) {
            return EnumActionResult.SUCCESS;
        }
        BlockPos at = world.getBlockState(pos).getBlock().isReplaceable(world, pos) ? pos : pos.offset(facing);
        if (!world.getBlockState(at).getBlock().isReplaceable(world, at) || !player.canPlayerEdit(at, facing, stack)) {
            return EnumActionResult.FAIL;
        }
        world.setBlockState(at, ModBlocks.RITUAL_SPHERE.getDefaultState(), 3);
        TileEntity te = world.getTileEntity(at);
        if (te instanceof TileRitualSphere) {
            ((TileRitualSphere) te).start(r, ticks(stack), player);
        }
        world.playSound(null, at, SoundEvents.BLOCK_END_PORTAL_FRAME_FILL, SoundCategory.BLOCKS, 0.8F, 1.2F);
        if (player instanceof EntityPlayerMP) {
            player.sendStatusMessage(Breach.grimoire("chaosshard.ritual.sphere.placed", I18n.translateToLocal(r.key())), true);
        }
        if (!player.isCreative()) {
            stack.shrink(1);
        }
        return EnumActionResult.SUCCESS;
    }

    /**
     * Сфера Тяги по хранилищу (сундук, бочка, ящик — всё, во что можно положить сверху): на крышке садится
     * Клещ Тяги — блок, который собирает вещи без срока. true — клещ посажен (или уже сидит), сфера обработана.
     */
    private static boolean placeBeetle(EntityPlayer player, World world, BlockPos pos, EnumFacing facing, ItemStack stack) {
        if (!BlockPullBeetle.hasInventory(world, pos)) {
            return false;
        }
        BlockPos at = pos.up();
        if (world.getBlockState(at).getBlock() == ModBlocks.PULL_BEETLE) {
            player.sendStatusMessage(Breach.grimoire("chaosshard.ritual.pull.beetle_there"), true);
            return true;
        }
        if (!world.getBlockState(at).getBlock().isReplaceable(world, at) || !player.canPlayerEdit(at, facing, stack)) {
            player.sendStatusMessage(Breach.grimoire("chaosshard.ritual.pull.beetle_no_room"), true);
            return true;
        }
        world.setBlockState(at, ModBlocks.PULL_BEETLE.getDefaultState(), 3);
        ((WorldServer) world).spawnParticle(EnumParticleTypes.PORTAL, at.getX() + 0.5, at.getY() + 0.2, at.getZ() + 0.5, 40, 0.2, 0.2, 0.2, 0.4);
        world.playSound(null, at, SoundEvents.BLOCK_END_PORTAL_FRAME_FILL, SoundCategory.BLOCKS, 0.8F, 1.6F);
        player.sendStatusMessage(Breach.grimoire("chaosshard.ritual.pull.beetle_placed", TilePullBeetle.RADIUS), true);
        if (player instanceof net.minecraft.entity.player.EntityPlayerMP) {
            ru.death.chaosshard.quest.Milestones.grant((net.minecraft.entity.player.EntityPlayerMP) player, ru.death.chaosshard.quest.Milestones.PULL_BEETLE);
        }
        if (!player.isCreative()) {
            stack.shrink(1);
        }
        return true;
    }

    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        Ritual r = Ritual.sphere(stack.getMetadata());
        tooltip.add(TextFormatting.GRAY + I18n.translateToLocalFormatted(r.key() + ".desc"));
        if (r == Ritual.CLEARING) {
            tooltip.add(TextFormatting.GREEN + I18n.translateToLocalFormatted("chaosshard.ritual.clearing.radius", radius(stack)));
        }
        if (r.endless()) {
            tooltip.add(TextFormatting.LIGHT_PURPLE + I18n.translateToLocal("chaosshard.ritual.sphere.endless"));
            tooltip.add(TextFormatting.DARK_GRAY + I18n.translateToLocal("chaosshard.ritual.sphere.hint"));
        } else if (r.duration > 0) {
            int t = ticks(stack);
            tooltip.add(TextFormatting.LIGHT_PURPLE + I18n.translateToLocalFormatted("chaosshard.ritual.sphere.left", t / 1200, (t / 20) % 60));
            tooltip.add(TextFormatting.DARK_GRAY + I18n.translateToLocal("chaosshard.ritual.sphere.hint"));
        } else if (r == Ritual.CORRUPTION || r == Ritual.GREAT_SURGE) {
            tooltip.add(TextFormatting.DARK_GRAY + I18n.translateToLocal("chaosshard.ritual.sphere.hint_anchor"));
        } else {
            tooltip.add(TextFormatting.DARK_GRAY + I18n.translateToLocal("chaosshard.ritual.sphere.hint_use"));
        }
    }

    @Override
    public boolean hasEffect(ItemStack stack) {
        return true;
    }
}
