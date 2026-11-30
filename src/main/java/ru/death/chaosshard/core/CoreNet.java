package ru.death.chaosshard.core;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldSavedData;
import ru.death.chaosshard.ChaosConfig;
import ru.death.chaosshard.lair.TileLair;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Сеть Живого Ядра: у каждого игрока одна, на все миры. Общий запас энергии живёт здесь, а не в блоках —
 * так узлы в разных мирах и в незагруженных чанках видят один и тот же запас.
 * Ёмкость = Ядра (по уровню) + Коконы. Без единого Ядра сеть спит: запас хранится, узлы стоят.
 */
public class CoreNet extends WorldSavedData {

    public static final String NAME = "chaosshard_corenet";

    /** Место блока сети: измерение и позиция. */
    public static String key(int dim, BlockPos pos) {
        return dim + "@" + pos.toLong();
    }

    public static int dimOf(String key) {
        return Integer.parseInt(key.substring(0, key.indexOf('@')));
    }

    public static BlockPos posOf(String key) {
        return BlockPos.fromLong(Long.parseLong(key.substring(key.indexOf('@') + 1)));
    }

    public static final class Net {
        public long energy;
        /** Ядра: место → уровень. */
        public final Map<String, Integer> cores = new LinkedHashMap<>();
        /** Коконы: место → ёмкость. */
        public final Map<String, Integer> cocoons = new LinkedHashMap<>();
        /** Жилодревы: место Сердцевины → ёмкость от ствола. */
        public final Map<String, Integer> trees = new LinkedHashMap<>();
        public final Map<String, Boolean> roots = new LinkedHashMap<>();
        public final Map<String, Boolean> sprouts = new LinkedHashMap<>();
        /** Жуки-переносчики: канал → (место → принимает ли). */
        public final Map<String, Map<String, Boolean>> beetles = new HashMap<>();
        /** Прошло за последнюю секунду (в среднем за тик): пришло в сеть и ушло из неё. */
        public long inAcc, outAcc;
        public int inRate, outRate;
        long lastSecond;

        public long capacity() {
            long c = 0;
            for (int lv : cores.values()) {
                c += TileLair.CAPACITY[Math.max(1, Math.min(3, lv)) - 1];
            }
            for (int v : cocoons.values()) {
                c += v;
            }
            for (int v : trees.values()) {
                c += v;
            }
            return c;
        }

        /** Самый высокий уровень Ядер (0 — Ядра нет). */
        public int level() {
            int l = 0;
            for (int lv : cores.values()) {
                l = Math.max(l, lv);
            }
            return l;
        }

        public boolean awake() {
            return !cores.isEmpty();
        }

        /** Отдача Отростка вне осквернённой земли за тик — по уровню лучшего Ядра. */
        public int outsideRate() {
            int l = level();
            return l <= 0 ? 0 : TileLair.OUTPUT[l - 1];
        }

        /** Положить в сеть до amount; вернёт, сколько вошло. */
        public long put(long amount, boolean simulate) {
            long n = Math.max(0, Math.min(amount, capacity() - energy));
            if (!simulate && n > 0) {
                energy += n;
                inAcc += n;
            }
            return n;
        }

        /** Взять из сети до amount; вернёт, сколько взято. */
        public long take(long amount, boolean simulate) {
            long n = Math.max(0, Math.min(amount, energy));
            if (!simulate && n > 0) {
                energy -= n;
                outAcc += n;
            }
            return n;
        }

        void second(long now) {
            if (now - lastSecond >= 20) {
                long dt = Math.max(1, now - lastSecond);
                inRate = (int) (inAcc / dt);
                outRate = (int) (outAcc / dt);
                inAcc = outAcc = 0;
                lastSecond = now;
            }
        }

        public List<String> receivers(String channel) {
            List<String> out = new ArrayList<>();
            Map<String, Boolean> m = beetles.get(channel);
            if (m != null) {
                for (Map.Entry<String, Boolean> e : m.entrySet()) {
                    if (e.getValue()) {
                        out.add(e.getKey());
                    }
                }
            }
            return out;
        }
    }

    private final Map<UUID, Net> nets = new HashMap<>();

    public CoreNet(String name) {
        super(name);
    }

    public static CoreNet get(World world) {
        CoreNet d = (CoreNet) world.getMapStorage().getOrLoadData(CoreNet.class, NAME);
        if (d == null) {
            d = new CoreNet(NAME);
            world.getMapStorage().setData(NAME, d);
        }
        return d;
    }

    public static Net of(World world, UUID owner) {
        return owner == null ? null : get(world).net(owner);
    }

    public Net net(UUID owner) {
        return nets.computeIfAbsent(owner, k -> new Net());
    }

    /** Раз в тик сервера: обновить счётчики «в секунду». */
    public void tick(long now) {
        for (Net n : nets.values()) {
            n.second(now);
        }
    }

    public static int cocoonCapacity() {
        return ChaosConfig.core.cocoonCapacity;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        nets.clear();
        NBTTagList l = nbt.getTagList("Nets", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound t = l.getCompoundTagAt(i);
            UUID id = t.getUniqueId("Id");
            if (id == null) {
                continue;
            }
            Net n = new Net();
            n.energy = t.getLong("Energy");
            readMap(t.getTagList("Cores", 10), n.cores);
            readMap(t.getTagList("Cocoons", 10), n.cocoons);
            readMap(t.getTagList("Trees", 10), n.trees);
            for (String k : readKeys(t.getTagList("Roots", 8))) {
                n.roots.put(k, true);
            }
            for (String k : readKeys(t.getTagList("Sprouts", 8))) {
                n.sprouts.put(k, true);
            }
            NBTTagList bl = t.getTagList("Beetles", 10);
            for (int j = 0; j < bl.tagCount(); j++) {
                NBTTagCompound b = bl.getCompoundTagAt(j);
                n.beetles.computeIfAbsent(b.getString("C"), k -> new LinkedHashMap<>()).put(b.getString("K"), b.getBoolean("R"));
            }
            nets.put(id, n);
        }
    }

    private static void readMap(NBTTagList l, Map<String, Integer> into) {
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound t = l.getCompoundTagAt(i);
            into.put(t.getString("K"), t.getInteger("V"));
        }
    }

    private static List<String> readKeys(NBTTagList l) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < l.tagCount(); i++) {
            out.add(l.getStringTagAt(i));
        }
        return out;
    }

    private static NBTTagList writeMap(Map<String, Integer> m) {
        NBTTagList l = new NBTTagList();
        for (Map.Entry<String, Integer> e : m.entrySet()) {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("K", e.getKey());
            t.setInteger("V", e.getValue());
            l.appendTag(t);
        }
        return l;
    }

    private static NBTTagList writeKeys(Iterable<String> keys) {
        NBTTagList l = new NBTTagList();
        for (String k : keys) {
            l.appendTag(new net.minecraft.nbt.NBTTagString(k));
        }
        return l;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        NBTTagList l = new NBTTagList();
        for (Map.Entry<UUID, Net> e : nets.entrySet()) {
            Net n = e.getValue();
            NBTTagCompound t = new NBTTagCompound();
            t.setUniqueId("Id", e.getKey());
            t.setLong("Energy", n.energy);
            t.setTag("Cores", writeMap(n.cores));
            t.setTag("Cocoons", writeMap(n.cocoons));
            t.setTag("Trees", writeMap(n.trees));
            t.setTag("Roots", writeKeys(n.roots.keySet()));
            t.setTag("Sprouts", writeKeys(n.sprouts.keySet()));
            NBTTagList bl = new NBTTagList();
            for (Map.Entry<String, Map<String, Boolean>> c : n.beetles.entrySet()) {
                for (Map.Entry<String, Boolean> b : c.getValue().entrySet()) {
                    NBTTagCompound bt = new NBTTagCompound();
                    bt.setString("C", c.getKey());
                    bt.setString("K", b.getKey());
                    bt.setBoolean("R", b.getValue());
                    bl.appendTag(bt);
                }
            }
            t.setTag("Beetles", bl);
            l.appendTag(t);
        }
        nbt.setTag("Nets", l);
        return nbt;
    }
}
