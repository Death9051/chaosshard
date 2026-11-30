package ru.death.chaosshard.heart;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

import javax.annotation.Nullable;

public class HeartGuiHandler implements IGuiHandler {

    public static final int HEART = 0;
    public static final int HARVESTER = 1;
    public static final int ANCHOR = 2;
    public static final int ENCHANTER = 3;
    public static final int LAIR = 4;
    public static final int ALTAR = 5;
    public static final int BEETLE = 6;

    @Nullable
    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
        if (id == HARVESTER && te instanceof TileHarvester) {
            return new ContainerHarvester(player.inventory, (TileHarvester) te);
        }
        if (id == ANCHOR && te instanceof ru.death.chaosshard.anchor.TileAnchor) {
            return new ru.death.chaosshard.anchor.ContainerAnchor(player, (ru.death.chaosshard.anchor.TileAnchor) te);
        }
        if (id == ENCHANTER && te instanceof ru.death.chaosshard.enchant.TileChaosEnchanter) {
            return new ru.death.chaosshard.enchant.ContainerChaosEnchanter(player, (ru.death.chaosshard.enchant.TileChaosEnchanter) te);
        }
        if (id == LAIR && te instanceof ru.death.chaosshard.lair.TileLair) {
            return new ru.death.chaosshard.lair.ContainerLair(player, (ru.death.chaosshard.lair.TileLair) te);
        }
        if (id == ALTAR && te instanceof ru.death.chaosshard.breach.TileBreachAltar) {
            return new ru.death.chaosshard.breach.ContainerBreachAltar(player, (ru.death.chaosshard.breach.TileBreachAltar) te);
        }
        if (id == BEETLE && te instanceof ru.death.chaosshard.core.TileCarrierBeetle) {
            return new ru.death.chaosshard.core.ContainerCarrierBeetle(player, (ru.death.chaosshard.core.TileCarrierBeetle) te);
        }
        return id == HEART && te instanceof TileHeart ? new ContainerHeart(player.inventory, (TileHeart) te) : null;
    }

    @Nullable
    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
        if (id == HARVESTER && te instanceof TileHarvester) {
            return new ru.death.chaosshard.heart.client.GuiHarvester(new ContainerHarvester(player.inventory, (TileHarvester) te));
        }
        if (id == ANCHOR && te instanceof ru.death.chaosshard.anchor.TileAnchor) {
            return new ru.death.chaosshard.anchor.client.GuiAnchor(
                    new ru.death.chaosshard.anchor.ContainerAnchor(player, (ru.death.chaosshard.anchor.TileAnchor) te));
        }
        if (id == ENCHANTER && te instanceof ru.death.chaosshard.enchant.TileChaosEnchanter) {
            return new ru.death.chaosshard.enchant.client.GuiChaosEnchanter(new ru.death.chaosshard.enchant.ContainerChaosEnchanter(
                    player, (ru.death.chaosshard.enchant.TileChaosEnchanter) te));
        }
        if (id == BEETLE && te instanceof ru.death.chaosshard.core.TileCarrierBeetle) {
            return new ru.death.chaosshard.core.client.GuiCarrierBeetle(
                    new ru.death.chaosshard.core.ContainerCarrierBeetle(player, (ru.death.chaosshard.core.TileCarrierBeetle) te));
        }
        if (id == ALTAR && te instanceof ru.death.chaosshard.breach.TileBreachAltar) {
            return new ru.death.chaosshard.breach.client.GuiBreachAltar(
                    new ru.death.chaosshard.breach.ContainerBreachAltar(player, (ru.death.chaosshard.breach.TileBreachAltar) te));
        }
        if (id == LAIR && te instanceof ru.death.chaosshard.lair.TileLair) {
            return new ru.death.chaosshard.lair.client.GuiLair(new ru.death.chaosshard.lair.ContainerLair(player, (ru.death.chaosshard.lair.TileLair) te));
        }
        return id == HEART && te instanceof TileHeart
                ? new ru.death.chaosshard.heart.client.GuiHeart(new ContainerHeart(player.inventory, (TileHeart) te)) : null;
    }
}
