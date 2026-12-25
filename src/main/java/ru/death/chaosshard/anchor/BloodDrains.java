package ru.death.chaosshard.anchor;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import ru.death.chaosshard.ChaosConfig;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Кровостоки по мирам. Моб с поля Жатвы умирает — его кровь (по здоровью) делится поровну между Кровостоками на земле
 * этого Якоря, а те сливают её в соседние пьедесталы и баки. Кровь — та, что у EvilCraft; без него Кровосток спит.
 */
public final class BloodDrains {

    public static final String BLOOD = "evilcraftblood";
    private static final Map<Integer, Set<BlockPos>> ALL = new HashMap<>();

    private BloodDrains() {
    }

    public static Fluid blood() {
        return FluidRegistry.getFluid(BLOOD);
    }

    static void add(World w, BlockPos p) {
        if (!w.isRemote) {
            ALL.computeIfAbsent(w.provider.getDimension(), k -> new HashSet<>()).add(p.toImmutable());
        }
    }

    static void remove(World w, BlockPos p) {
        if (!w.isRemote) {
            Set<BlockPos> s = ALL.get(w.provider.getDimension());
            if (s != null) {
                s.remove(p);
            }
        }
    }

    /** Кровостоки на земле Якоря a (загруженные). */
    public static List<TileBloodDrain> of(TileAnchor a) {
        List<TileBloodDrain> out = new ArrayList<>();
        World w = a.getWorld();
        Set<BlockPos> s = ALL.get(w.provider.getDimension());
        if (s == null) {
            return out;
        }
        for (BlockPos p : s) {
            if (!w.isBlockLoaded(p)) {
                continue;
            }
            TileEntity te = w.getTileEntity(p);
            if (te instanceof TileBloodDrain && TileAnchor.covering(w, p) == a) {
                out.add((TileBloodDrain) te);
            }
        }
        return out;
    }

    /** Сколько крови даёт моб, мВ. */
    public static int bloodOf(EntityLivingBase e) {
        return Math.round(e.getMaxHealth() * ChaosConfig.anchorBlood());
    }

    /** Моб с поля Якоря a умер: раздать его кровь Кровостокам. Вернёт, сколько разлито. */
    public static int feed(TileAnchor a, EntityLivingBase e) {
        if (blood() == null) {
            return 0;
        }
        List<TileBloodDrain> ds = of(a);
        if (ds.isEmpty()) {
            return 0;
        }
        int total = bloodOf(e), given = 0;
        int each = Math.max(1, total / ds.size());
        for (TileBloodDrain d : ds) {
            given += d.receive(each);
        }
        if (given > 0 && a.getOwner() != null && a.getWorld().getMinecraftServer() != null) {
            net.minecraft.entity.player.EntityPlayerMP p = a.getWorld().getMinecraftServer().getPlayerList().getPlayerByUUID(a.getOwner());
            if (p != null) {
                ru.death.chaosshard.quest.Milestones.grant(p, ru.death.chaosshard.quest.Milestones.BLOOD_DRAINED);
            }
        }
        return given;
    }
}
