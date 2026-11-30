package ru.death.chaosshard.core;

import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import ru.death.chaosshard.ChaosConfig;
import ru.death.chaosshard.init.ModItems;

/** ПКМ Эссенцией Хаоса по обычной овце — она становится Искроруном. */
public class SparkSheepEvents {

    @SubscribeEvent
    public void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != EnumHand.MAIN_HAND || !(event.getTarget() instanceof EntitySheep)
                || event.getTarget() instanceof EntitySparkSheep) {
            return;
        }
        ItemStack held = event.getItemStack();
        int cost = ChaosConfig.core.sheepConvertCost;
        if (held.getItem() != ModItems.CHAOS_ESSENCE || held.getCount() < cost) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
        if (!event.getWorld().isRemote) {
            EntitySparkSheep.convert((EntitySheep) event.getTarget(), event.getEntityPlayer());
            if (!event.getEntityPlayer().isCreative()) {
                held.shrink(cost);
            }
        }
    }
}
