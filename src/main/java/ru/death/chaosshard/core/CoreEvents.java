package ru.death.chaosshard.core;

import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Раз в тик сервера — счётчики «пришло/ушло в секунду» у сетей Ядер. */
public class CoreEvents {

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        net.minecraft.server.MinecraftServer srv = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (srv == null || srv.getWorld(0) == null) {
            return;
        }
        CoreNet.get(srv.getWorld(0)).tick(srv.getWorld(0).getTotalWorldTime());
    }
}
