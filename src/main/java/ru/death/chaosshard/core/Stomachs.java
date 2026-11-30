package ru.death.chaosshard.core;

import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;
import ru.death.chaosshard.ChaosConfig;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Желудки по мирам и их подкормка: растущие постройки рядом (Жилодрев, Целебный бутон) спрашивают здесь,
 * есть ли поблизости сытый Желудок, и если есть — растут быстрее, а Желудок тратит жижу.
 */
public final class Stomachs {

    private static final Map<Integer, Set<BlockPos>> ALL = new HashMap<>();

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

    /** Множитель роста для постройки в точке at: тратит жижу ближайшего сытого Желудка. Без Желудка — 1. */
    public static double boost(World w, BlockPos at) {
        Set<BlockPos> s = ALL.get(w.provider.getDimension());
        if (s == null || s.isEmpty()) {
            return 1.0;
        }
        int r = ChaosConfig.core.stomachRadius;
        for (BlockPos p : s) {
            if (Math.abs(p.getX() - at.getX()) > r || Math.abs(p.getY() - at.getY()) > r || Math.abs(p.getZ() - at.getZ()) > r
                    || !w.isBlockLoaded(p)) {
                continue;
            }
            net.minecraft.tileentity.TileEntity te = w.getTileEntity(p);
            if (te instanceof TileStomach && ((TileStomach) te).spend(1)) {
                return ChaosConfig.core.stomachBoost;
            }
        }
        return 1.0;
    }

    /** Сколько жижи даёт предмет (на одну штуку). 0 — Желудок такое не ест. */
    public static int value(ItemStack s) {
        if (s.isEmpty()) {
            return 0;
        }
        int v = 0;
        if (s.getItem() instanceof ItemFood) {
            v = ((ItemFood) s.getItem()).getHealAmount(s);
        }
        String id = s.getItem().getRegistryName() == null ? "" : s.getItem().getRegistryName().toString();
        int[] ores = OreDictionary.getOreIDs(s);
        for (String line : ChaosConfig.core.stomachFood) {
            int eq = line.lastIndexOf('=');
            if (eq < 0) {
                continue;
            }
            String key = line.substring(0, eq).trim();
            int val;
            try {
                val = Integer.parseInt(line.substring(eq + 1).trim());
            } catch (NumberFormatException e) {
                continue;
            }
            if (key.startsWith("ore:")) {
                int want = OreDictionary.doesOreNameExist(key.substring(4)) ? OreDictionary.getOreID(key.substring(4)) : -1;
                for (int o : ores) {
                    if (o == want) {
                        v = Math.max(v, val);
                    }
                }
            } else {
                int at = key.indexOf('@');
                String k = at < 0 ? key : key.substring(0, at);
                if (k.equals(id) && (at < 0 || Integer.toString(s.getMetadata()).equals(key.substring(at + 1)))) {
                    v = Math.max(v, val);
                }
            }
        }
        return v * 10;
    }

    private Stomachs() {
    }
}
