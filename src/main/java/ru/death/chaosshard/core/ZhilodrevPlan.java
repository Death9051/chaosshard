package ru.death.chaosshard.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Форма Жилодрева, выведенная из зерна: ствол (с изгибами), корни у основания, ветви и кроны.
 * Каждый блок знает родителя: он растёт, только когда родитель на месте, так что срубленная ветвь не отрастает в воздухе.
 * Порядок — порядок роста: ствол, корни, ветви, потом кроны изнутри наружу.
 */
public final class ZhilodrevPlan {

    public static final byte LOG_Y = 0, LOG_X = 1, LOG_Z = 2, LEAF = 3;

    public final List<int[]> pos = new ArrayList<>();
    public final List<Byte> type = new ArrayList<>();
    /** Индекс родителя или -1 (Сердцевина). */
    public final List<Integer> parent = new ArrayList<>();
    public int height, branches, logs, leaves;

    private final Map<Long, Integer> at = new HashMap<>();

    private static long k(int x, int y, int z) {
        return ((long) (x + 512) << 40) | ((long) (y + 512) << 20) | (z + 512);
    }

    public int size() {
        return pos.size();
    }

    public boolean has(int x, int y, int z) {
        return x == 0 && y == 0 && z == 0 || at.containsKey(k(x, y, z));
    }

    private int add(int x, int y, int z, byte t, int par) {
        Integer was = at.get(k(x, y, z));
        if (was != null || x == 0 && y == 0 && z == 0) {
            return was == null ? -1 : was;
        }
        pos.add(new int[]{x, y, z});
        type.add(t);
        parent.add(par);
        at.put(k(x, y, z), pos.size() - 1);
        if (t == LEAF) {
            leaves++;
        } else {
            logs++;
        }
        return pos.size() - 1;
    }

    private int idx(int x, int y, int z) {
        Integer i = at.get(k(x, y, z));
        return i == null ? -1 : i;
    }

    public static ZhilodrevPlan generate(long seed) {
        ZhilodrevPlan p = new ZhilodrevPlan();
        Random r = new Random(seed);
        int h = 6 + r.nextInt(7);
        p.height = h;
        // ствол: растёт вверх, изредка шагает вбок (не дальше 2 от основания)
        int x = 0, z = 0, last = -1;
        List<int[]> trunk = new ArrayList<>();
        List<Integer> trunkIdx = new ArrayList<>();
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        float lean = 0.08F + r.nextFloat() * 0.17F;
        for (int y = 1; y <= h; y++) {
            last = p.add(x, y, z, LOG_Y, last);
            trunk.add(new int[]{x, y, z});
            trunkIdx.add(last);
            if (y > 2 && y < h - 1 && r.nextFloat() < lean) {
                int[] d = dirs[r.nextInt(4)];
                if (Math.abs(x + d[0]) <= 2 && Math.abs(z + d[1]) <= 2) {
                    x += d[0];
                    z += d[1];
                    last = p.add(x, y, z, d[0] != 0 ? LOG_X : LOG_Z, last);
                    trunk.add(new int[]{x, y, z});
                    trunkIdx.add(last);
                }
            }
        }
        int[] top = trunk.get(trunk.size() - 1);
        int topIdx = trunkIdx.get(trunkIdx.size() - 1);
        // корни у основания, на уровне земли
        int roots = r.nextInt(4);
        List<int[]> rd = new ArrayList<>(java.util.Arrays.asList(dirs));
        java.util.Collections.shuffle(rd, r);
        for (int i = 0; i < roots; i++) {
            int[] d = rd.get(i);
            p.add(d[0], 0, d[1], d[0] != 0 ? LOG_X : LOG_Z, -1);
        }
        // ветви: веером вокруг ствола, со своей длиной и подъёмом
        int nb = 2 + r.nextInt(3);
        p.branches = nb;
        double base = r.nextDouble() * Math.PI * 2;
        List<int[]> crowns = new ArrayList<>();
        List<Integer> crownIdx = new ArrayList<>();
        for (int b = 0; b < nb; b++) {
            double yaw = base + b * Math.PI * 2 / nb + (r.nextDouble() - 0.5) * 0.9;
            int lo = Math.max(3, (int) Math.round(h * 0.45)), hi = Math.max(lo, h - 2);
            int startY = lo + r.nextInt(hi - lo + 1);
            int si = 0;
            for (int i = 0; i < trunk.size(); i++) {
                if (trunk.get(i)[1] == startY) {
                    si = i;
                }
            }
            int[] s = trunk.get(si);
            int par = trunkIdx.get(si);
            int len = 2 + r.nextInt(4);
            double rise = 0.25 + r.nextDouble() * 0.5;
            double fx = s[0], fy = s[1], fz = s[2];
            int cx = s[0], cy = s[1], cz = s[2];
            for (int step = 0; step < len; step++) {
                fx += Math.cos(yaw);
                fz += Math.sin(yaw);
                fy += rise;
                int tx = (int) Math.round(fx), ty = (int) Math.round(fy), tz = (int) Math.round(fz);
                // идём к цели по одной оси за шаг, чтобы ветвь была сплошной
                while (cx != tx || cy != ty || cz != tz) {
                    byte t;
                    if (cx != tx && (Math.abs(tx - cx) >= Math.abs(tz - cz))) {
                        cx += Integer.signum(tx - cx);
                        t = LOG_X;
                    } else if (cz != tz) {
                        cz += Integer.signum(tz - cz);
                        t = LOG_Z;
                    } else {
                        cy += Integer.signum(ty - cy);
                        t = LOG_Y;
                    }
                    int was = p.idx(cx, cy, cz);
                    par = was >= 0 ? was : p.add(cx, cy, cz, t, par);
                }
            }
            crowns.add(new int[]{cx, cy, cz});
            crownIdx.add(par);
        }
        crowns.add(top);
        crownIdx.add(topIdx);
        // кроны: комья листвы с рваным краем, растут от ветви наружу
        for (int c = 0; c < crowns.size(); c++) {
            int[] o = crowns.get(c);
            boolean isTop = c == crowns.size() - 1;
            double rx = 1.6 + r.nextDouble() * 1.1 + (isTop ? 0.4 : 0);
            double rz = rx + (r.nextDouble() - 0.5) * 0.8;
            double ry = 1.2 + r.nextDouble() * 0.9;
            double lift = isTop ? 0.6 : 0.3;
            List<int[]> cand = new ArrayList<>();
            int R = 4;
            for (int dx = -R; dx <= R; dx++) {
                for (int dy = -R; dy <= R; dy++) {
                    for (int dz = -R; dz <= R; dz++) {
                        double d = sq(dx / rx) + sq((dy - lift) / ry) + sq(dz / rz);
                        if (d <= 1.0 + (r.nextDouble() * 0.45 - 0.3) && r.nextFloat() > 0.08F) {
                            cand.add(new int[]{o[0] + dx, o[1] + dy, o[2] + dz});
                        }
                    }
                }
            }
            cand.sort((a, b2) -> Double.compare(dist(a, o), dist(b2, o)));
            for (int[] q : cand) {
                if (q[1] < 1 || p.has(q[0], q[1], q[2])) {
                    continue;
                }
                int par = -1;
                for (int[] d : new int[][]{{0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}}) {
                    int n = p.idx(q[0] + d[0], q[1] + d[1], q[2] + d[2]);
                    if (n >= 0) {
                        par = n;
                        break;
                    }
                }
                if (par >= 0) {
                    p.add(q[0], q[1], q[2], LEAF, par);
                }
            }
        }
        return p;
    }

    private static double sq(double v) {
        return v * v;
    }

    private static double dist(int[] a, int[] o) {
        return sq(a[0] - o[0]) + sq(a[1] - o[1]) + sq(a[2] - o[2]);
    }
}
