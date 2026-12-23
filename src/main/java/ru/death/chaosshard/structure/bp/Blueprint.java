package ru.death.chaosshard.structure.bp;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Чертёж постройки без зависимостей от Minecraft: блоки — строки вида
 * {@code minecraft:quartz_block[variant=lines_y]}. Тот же код ставит постройку в мир
 * и рисует превью вне игры, поэтому превью совпадает с игрой.
 *
 * Координаты относительные: (0, 0, 0) — центр на уровне земли (первый слой над грунтом).
 */
public class Blueprint {

    public static final String AIR = "minecraft:air";

    public final String name;
    public final Map<Long, String> blocks = new LinkedHashMap<>();
    /** Сундуки: x, y, z, сторона (0 юг, 1 запад, 2 север, 3 восток) + таблица добычи. */
    public final List<Mark> chests = new ArrayList<>();
    /** Стража: x, y, z + вид. */
    public final List<Mark> guards = new ArrayList<>();
    /** Особые точки (лучи, страж-босс и т. п.). */
    public final List<Mark> marks = new ArrayList<>();
    /** Столбы фундамента: под этими точками в мире добивается опора до грунта. */
    public final Map<Long, String> footings = new LinkedHashMap<>();

    /** До этой высоты всё, чего нет в чертеже, расчищается (холмы на месте города). −1 — только зелень. */
    public int clearTo = -1;
    /** Цвет знамён (имя EnumDyeColor); null — как есть. */
    public String banner;

    public static final class Mark {
        public final int x, y, z, facing;
        public final String kind;

        Mark(int x, int y, int z, int facing, String kind) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.facing = facing;
            this.kind = kind;
        }
    }

    public Blueprint(String name) {
        this.name = name;
    }

    public static long key(int x, int y, int z) {
        return ((long) (x + 512) << 40) | ((long) (y + 512) << 20) | (long) (z + 512);
    }

    public static int kx(long k) {
        return (int) ((k >> 40) & 0xFFFFF) - 512;
    }

    public static int ky(long k) {
        return (int) ((k >> 20) & 0xFFFFF) - 512;
    }

    public static int kz(long k) {
        return (int) (k & 0xFFFFF) - 512;
    }

    // ------------------------------------------------------------------ запись

    public void set(int x, int y, int z, String id) {
        blocks.put(key(x, y, z), id);
    }

    public void setIfEmpty(int x, int y, int z, String id) {
        blocks.putIfAbsent(key(x, y, z), id);
    }

    public String get(int x, int y, int z) {
        return blocks.get(key(x, y, z));
    }

    public boolean has(int x, int y, int z) {
        String s = get(x, y, z);
        return s != null && !s.equals(AIR);
    }

    public void clear(int x, int y, int z) {
        set(x, y, z, AIR);
    }

    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, String id) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                    set(x, y, z, id);
                }
            }
        }
    }

    /** Диск (круг) радиуса r на высоте y. */
    public void disc(int cx, int y, int cz, double r, String id) {
        int R = (int) Math.ceil(r);
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                if (x * x + z * z <= r * r + 0.01) {
                    set(cx + x, y, cz + z, id);
                }
            }
        }
    }

    /** Кольцо толщиной в блок: клетки на расстоянии (r-1, r]. */
    public void ring(int cx, int y, int cz, double r, String id) {
        int R = (int) Math.ceil(r);
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= r + 0.01 && d > r - 1.0) {
                    set(cx + x, y, cz + z, id);
                }
            }
        }
    }

    /** Клетки кольца, по которым удобно ставить что-то поштучно. */
    public static List<int[]> ringCells(double r) {
        List<int[]> out = new ArrayList<>();
        int R = (int) Math.ceil(r);
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= r + 0.01 && d > r - 1.0) {
                    out.add(new int[]{x, z});
                }
            }
        }
        return out;
    }

    /** Клетки оболочки: outer >= d > inner - 1 (без дыр между слоями разного радиуса). */
    public static List<int[]> shellCells(double outer, double inner) {
        List<int[]> out = new ArrayList<>();
        int R = (int) Math.ceil(outer);
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= outer + 0.01 && d > inner - 1.0) {
                    out.add(new int[]{x, z});
                }
            }
        }
        return out;
    }

    public void chest(int x, int y, int z, int facing, String loot) {
        set(x, y, z, "minecraft:chest[facing=" + face(facing) + "]");
        chests.add(new Mark(x, y, z, facing, loot));
    }

    public void guard(int x, int y, int z, String kind) {
        guards.add(new Mark(x, y, z, 0, kind));
    }

    public void mark(int x, int y, int z, String kind) {
        marks.add(new Mark(x, y, z, 0, kind));
    }

    public void footing(int x, int z, String id) {
        footings.put(key(x, 0, z), id);
    }

    /** Под всеми клетками нижнего слоя (y = yMin) — опора из id. */
    public void footingsUnder(int yMin, String id) {
        for (long k : blocks.keySet()) {
            if (ky(k) == yMin && !blocks.get(k).equals(AIR)) {
                footings.put(key(kx(k), yMin, kz(k)), id);
            }
        }
    }

    public static String face(int f) {
        switch (f & 3) {
            case 0: return "south";
            case 1: return "west";
            case 2: return "north";
            default: return "east";
        }
    }

    /** Сторона «наружу» для клетки (x, z) относительно центра. */
    public static String outward(int x, int z) {
        if (Math.abs(x) >= Math.abs(z)) {
            return x >= 0 ? "east" : "west";
        }
        return z >= 0 ? "south" : "north";
    }

    public static String opposite(String f) {
        switch (f) {
            case "east": return "west";
            case "west": return "east";
            case "north": return "south";
            default: return "north";
        }
    }

    public int[] bounds() {
        int[] b = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        for (long k : blocks.keySet()) {
            int x = kx(k), y = ky(k), z = kz(k);
            b[0] = Math.min(b[0], x);
            b[1] = Math.min(b[1], y);
            b[2] = Math.min(b[2], z);
            b[3] = Math.max(b[3], x);
            b[4] = Math.max(b[4], y);
            b[5] = Math.max(b[5], z);
        }
        return b;
    }

    // ------------------------------------------------------------------ вставка с поворотом

    /** Повернуть строку блока на rot×90° по часовой (facing, axis, lines). */
    public static String turn(String id, int rot) {
        int br = id.indexOf('[');
        if ((rot & 3) == 0 || br < 0) {
            return id;
        }
        String[] kv = id.substring(br + 1, id.length() - 1).split(",");
        for (int i = 0; i < kv.length; i++) {
            if (kv[i].startsWith("facing=")) {
                String f = kv[i].substring(7);
                for (int k = 0; k < (rot & 3); k++) {
                    f = f.equals("north") ? "east" : f.equals("east") ? "south" : f.equals("south") ? "west" : f.equals("west") ? "north" : f;
                }
                kv[i] = "facing=" + f;
            } else if ((rot & 1) == 1 && kv[i].equals("axis=x")) {
                kv[i] = "axis=z";
            } else if ((rot & 1) == 1 && kv[i].equals("axis=z")) {
                kv[i] = "axis=x";
            }
        }
        return id.substring(0, br + 1) + String.join(",", kv) + "]";
    }

    /** Вставить другой чертёж: центр в (cx, y, cz), поворот rot×90° по часовой. */
    public void stamp(Blueprint s, int cx, int y0, int cz, int rot) {
        for (Map.Entry<Long, String> e : s.blocks.entrySet()) {
            int[] p = turned(kx(e.getKey()), kz(e.getKey()), rot);
            set(cx + p[0], y0 + ky(e.getKey()), cz + p[1], turn(e.getValue(), rot));
        }
        for (Mark m : s.chests) {
            int[] p = turned(m.x, m.z, rot);
            chests.add(new Mark(cx + p[0], y0 + m.y, cz + p[1], m.facing + rot & 3, m.kind));
        }
        for (Mark m : s.guards) {
            int[] p = turned(m.x, m.z, rot);
            guard(cx + p[0], y0 + m.y, cz + p[1], m.kind);
        }
        for (Mark m : s.marks) {
            int[] p = turned(m.x, m.z, rot);
            mark(cx + p[0], y0 + m.y, cz + p[1], m.kind);
        }
    }

    static int[] turned(int x, int z, int rot) {
        for (int i = 0; i < (rot & 3); i++) {
            int t = x;
            x = -z;
            z = t;
        }
        return new int[]{x, z};
    }

    static final int[][] DIR = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}};

    /**
     * Лестничный марш из n ступеней от (x, y, z) в сторону dir (0 юг, 1 запад, 2 север, 3 восток), шириной w вправо по оси.
     * Под ступенями сплошная кладка, над ними три блока воздуха (в том числе сквозь перекрытие).
     */
    public void flight(int x, int y, int z, int dir, int n, int w, String stair, String under) {
        int dx = DIR[dir][0], dz = DIR[dir][1];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < w; j++) {
                int px = x + dx * i + (dx == 0 ? j : 0), pz = z + dz * i + (dz == 0 ? j : 0);
                for (int k = 0; k < i; k++) {
                    set(px, y + k, pz, under);
                }
                set(px, y + i, pz, stair + "[facing=" + face(dir) + "]");
                for (int k = 1; k <= 3; k++) {
                    clear(px, y + i + k, pz);
                }
            }
        }
    }

    /** Дверь в два блока; dir — куда смотрит. */
    public void door(int x, int y, int z, int dir, String wood) {
        String id = wood.equals("oak") ? "wooden_door" : wood + "_door";   // дубовая дверь в 1.12 зовётся просто wooden_door
        set(x, y, z, "minecraft:" + id + "[facing=" + face(dir) + ",half=lower,hinge=left]");
        set(x, y + 1, z, "minecraft:" + id + "[facing=" + face(dir) + ",half=upper,hinge=left]");
    }

    /** Кровать: изножье в (x, z), изголовье в сторону dir. */
    public void bed(int x, int y, int z, int dir) {
        set(x, y, z, "minecraft:bed[facing=" + face(dir) + ",part=foot]");
        set(x + DIR[dir][0], y, z + DIR[dir][1], "minecraft:bed[facing=" + face(dir) + ",part=head]");
    }

    /** Факел на стене: светит в сторону dir, держится за блок с обратной стороны. */
    public void torch(int x, int y, int z, int dir) {
        set(x, y, z, "minecraft:torch[facing=" + face(dir) + "]");
    }
}
