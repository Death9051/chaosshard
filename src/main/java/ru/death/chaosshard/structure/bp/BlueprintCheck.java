package ru.death.chaosshard.structure.bp;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Проверка чертежа без Minecraft: везде ли можно пройти и нет ли в стенах замурованных пустот и дыр.
 * <ul>
 * <li>обход пешком от входа: шаг, подъём на блок, спуск до трёх, лестницы, люки, двери;</li>
 * <li>пустота — область воздуха, куда пешком не попасть;</li>
 * <li>дыра — из комнаты (метка room) при закрытых дверях виден путь наружу.</li>
 * </ul>
 */
public final class BlueprintCheck {

    final Blueprint b;
    final int[] bb;
    final int nx, ny, nz;
    /** 0 воздух и проходимое, 1 твёрдое, 2 забор и стенка (выше блока), 3 лестница, 4 дверь, люк, калитка, барьер. */
    final byte[] c;
    final boolean[] walk;

    public BlueprintCheck(Blueprint b) {
        this.b = b;
        int[] o = b.bounds();
        bb = new int[]{o[0] - 2, o[1] - 1, o[2] - 2, o[3] + 2, o[4] + 3, o[5] + 2};
        nx = bb[3] - bb[0] + 1;
        ny = bb[4] - bb[1] + 1;
        nz = bb[5] - bb[2] + 1;
        c = new byte[nx * ny * nz];
        walk = new boolean[c.length];
        for (int y = 0; y < ny; y++) {
            for (int x = 0; x < nx; x++) {
                for (int z = 0; z < nz; z++) {
                    String s = b.get(x + bb[0], y + bb[1], z + bb[2]);
                    // вне чертежа ниже земли грунт
                    c[i(x, y, z)] = s == null ? (byte) (y + bb[1] <= 0 ? 1 : 0) : kind(s);
                }
            }
        }
    }

    int i(int x, int y, int z) {
        return (y * nx + x) * nz + z;
    }

    int at(int x, int y, int z) {
        return i(x - bb[0], y - bb[1], z - bb[2]);
    }

    static byte kind(String s) {
        int br = s.indexOf('[');
        String n = br < 0 ? s : s.substring(0, br);
        n = n.substring(n.indexOf(':') + 1);
        if (n.equals("air") || n.endsWith("torch") || n.equals("carpet") || n.contains("banner") || n.endsWith("flower")
                || n.equals("tallgrass") || n.equals("double_plant") || n.endsWith("pressure_plate") || n.equals("web") || n.equals("vine")) {
            return 0;
        }
        if (n.equals("ladder")) {
            return 3;
        }
        if (n.endsWith("_door") || n.endsWith("trapdoor") || n.endsWith("fence_gate") || n.equals("capital_barrier")) {
            return 4;
        }
        if (n.endsWith("fence") || n.equals("cobblestone_wall")) {
            return 2;
        }
        return 1;
    }

    boolean in(int x, int y, int z) {
        return x >= 0 && y >= 0 && z >= 0 && x < nx && y < ny && z < nz;
    }

    boolean free(int x, int y, int z) {
        return !in(x, y, z) || c[i(x, y, z)] == 0 || c[i(x, y, z)] >= 3;
    }

    boolean climb(int x, int y, int z) {
        return in(x, y, z) && (c[i(x, y, z)] == 3 || c[i(x, y, z)] == 4 && y > 0 && c[i(x, y - 1, z)] == 3);
    }

    boolean stand(int x, int y, int z) {
        if (!in(x, y, z) || y == 0 || !free(x, y, z) || !free(x, y + 1, z)) {
            return false;
        }
        return c[i(x, y - 1, z)] == 1 || climb(x, y, z) || c[i(x, y - 1, z)] == 4 && climb(x, y - 1, z);
    }

    static final int[][] D = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** Обойти пешком от точки (координаты чертежа). */
    public BlueprintCheck from(int x, int y, int z) {
        ArrayDeque<int[]> q = new ArrayDeque<>();
        int[] s = {x - bb[0], y - bb[1], z - bb[2]};
        if (!stand(s[0], s[1], s[2])) {
            return this;
        }
        q.add(s);
        walk[i(s[0], s[1], s[2])] = true;
        while (!q.isEmpty()) {
            int[] p = q.poll();
            int px = p[0], py = p[1], pz = p[2];
            if (climb(px, py, pz) || climb(px, py - 1, pz)) {
                go(q, px, py + 1, pz);
                go(q, px, py - 1, pz);
            }
            for (int[] d : D) {
                int tx = px + d[0], tz = pz + d[1];
                go(q, tx, py, tz);
                if (free(px, py + 2, pz)) {
                    go(q, tx, py + 1, tz);
                }
                if (free(tx, py + 1, tz) && free(tx, py, tz)) {
                    for (int k = 1; k <= 3 && free(tx, py - k, tz); k++) {
                        if (stand(tx, py - k, tz)) {
                            go(q, tx, py - k, tz);
                            break;
                        }
                    }
                }
            }
        }
        return this;
    }

    void go(ArrayDeque<int[]> q, int x, int y, int z) {
        if (stand(x, y, z) && !walk[i(x, y, z)]) {
            walk[i(x, y, z)] = true;
            q.add(new int[]{x, y, z});
        }
    }

    public boolean reached(int x, int y, int z) {
        return in(x - bb[0], y - bb[1], z - bb[2]) && walk[at(x, y, z)];
    }

    /** Можно ли встать рядом с точкой (сундук, маяк): в двух блоках по горизонтали, до двух ниже. */
    public boolean near(int x, int y, int z) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -2; dy <= 1; dy++) {
                    if (Math.abs(dx) + Math.abs(dz) <= 2 && reached(x + dx, y + dy, z + dz)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Область воздуха из точки; doors — проходить ли сквозь двери. Возвращает клетки. */
    List<int[]> air(int x, int y, int z, boolean doors, boolean[] seen) {
        List<int[]> out = new ArrayList<>();
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{x, y, z});
        seen[i(x, y, z)] = true;
        while (!q.isEmpty()) {
            int[] p = q.poll();
            out.add(p);
            for (int k = 0; k < 6; k++) {
                int tx = p[0] + (k == 0 ? 1 : k == 1 ? -1 : 0), ty = p[1] + (k == 2 ? 1 : k == 3 ? -1 : 0), tz = p[2] + (k == 4 ? 1 : k == 5 ? -1 : 0);
                if (!in(tx, ty, tz) || seen[i(tx, ty, tz)]) {
                    continue;
                }
                byte t = c[i(tx, ty, tz)];
                if (t == 0 || t == 3 || t == 4 && doors) {
                    seen[i(tx, ty, tz)] = true;
                    q.add(new int[]{tx, ty, tz});
                }
            }
        }
        return out;
    }

    /** Все замечания; пусто — всё хорошо. */
    public List<String> problems() {
        List<String> out = new ArrayList<>();
        // замурованные пустоты
        boolean[] seen = new boolean[c.length];
        for (int y = 0; y < ny; y++) {
            for (int x = 0; x < nx; x++) {
                for (int z = 0; z < nz; z++) {
                    if (seen[i(x, y, z)] || c[i(x, y, z)] != 0) {
                        continue;
                    }
                    List<int[]> a = air(x, y, z, true, seen);
                    boolean ok = false;
                    for (int[] p : a) {
                        ok |= walk[i(p[0], p[1], p[2])];
                    }
                    if (!ok) {
                        out.add("пустота " + a.size() + " у " + (x + bb[0]) + "," + (y + bb[1]) + "," + (z + bb[2]));
                    }
                }
            }
        }
        // под крышей, но не дойти: пол от 6 клеток
        boolean[] s2 = new boolean[c.length];
        for (int y = 1; y < ny; y++) {
            for (int x = 0; x < nx; x++) {
                for (int z = 0; z < nz; z++) {
                    if (s2[i(x, y, z)] || walk[i(x, y, z)] || !stand(x, y, z) || !roofed(x, y, z)) {
                        continue;
                    }
                    ArrayDeque<int[]> q = new ArrayDeque<>();
                    q.add(new int[]{x, z});
                    s2[i(x, y, z)] = true;
                    int n = 0;
                    boolean ledge = false;   // карниз или верх мебели: с него видно место, где ходят
                    while (!q.isEmpty()) {
                        int[] p = q.poll();
                        n++;
                        for (int[] d : D) {
                            int tx = p[0] + d[0], tz = p[1] + d[1];
                            for (int k = 0; !ledge && free(tx, y - k, tz); k++) {
                                ledge = !in(tx, y - k, tz) || walk[i(tx, y - k, tz)];
                            }
                            if (in(tx, y, tz) && !s2[i(tx, y, tz)] && !walk[i(tx, y, tz)] && stand(tx, y, tz) && roofed(tx, y, tz)) {
                                s2[i(tx, y, tz)] = true;
                                q.add(new int[]{tx, tz});
                            }
                        }
                    }
                    if (n >= 3 && !ledge) {
                        out.add("не дойти: пол " + n + " у " + (x + bb[0]) + "," + (y + bb[1]) + "," + (z + bb[2]));
                    }
                }
            }
        }
        Set<String> once = new HashSet<>();
        for (Blueprint.Mark m : b.marks) {
            if ("room".equals(m.kind)) {
                if (!reached(m.x, m.y, m.z)) {
                    out.add("комната недоступна " + m.x + "," + m.y + "," + m.z);
                    continue;
                }
                List<int[]> a = air(m.x - bb[0], m.y - bb[1], m.z - bb[2], false, new boolean[c.length]);
                for (int[] p : a) {
                    if (p[1] == ny - 1) {
                        out.add("дыра наружу из комнаты " + m.x + "," + m.y + "," + m.z + leak(m));
                        break;
                    }
                }
            } else if ("citizen".equals(m.kind) || "king".equals(m.kind) || "rift".equals(m.kind)) {
                if (!reached(m.x, m.y, m.z)) {
                    out.add(m.kind + " недоступен " + m.x + "," + m.y + "," + m.z);
                }
            } else if ("beam".equals(m.kind) && !near(m.x, m.y, m.z)) {
                out.add("к маяку не подойти " + m.x + "," + m.y + "," + m.z);
            }
        }
        for (Blueprint.Mark m : b.guards) {
            if (!reached(m.x, m.y, m.z)) {
                out.add("стража " + m.kind + " в недоступном месте " + m.x + "," + m.y + "," + m.z);
            }
            if (!once.add(m.x + "," + m.y + "," + m.z)) {
                out.add("два стража в одной клетке " + m.x + "," + m.y + "," + m.z);
            }
        }
        for (Blueprint.Mark m : b.chests) {
            if (!near(m.x, m.y, m.z)) {
                out.add("к сундуку не подойти " + m.x + "," + m.y + "," + m.z);
            }
            if (!b.get(m.x, m.y, m.z).contains("chest")) {
                out.add("сундук перекрыт " + m.x + "," + m.y + "," + m.z);
            }
        }
        return out;
    }

    /** Где именно дыра: первая клетка под открытым небом на кратчайшем пути. */
    String leak(Blueprint.Mark m) {
        boolean[] seen = new boolean[c.length];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        int[] s = {m.x - bb[0], m.y - bb[1], m.z - bb[2]};
        q.add(s);
        seen[i(s[0], s[1], s[2])] = true;
        while (!q.isEmpty()) {
            int[] p = q.poll();
            if (!roofed(p[0], p[1], p[2])) {
                return " (выход у " + (p[0] + bb[0]) + "," + (p[1] + bb[1]) + "," + (p[2] + bb[2]) + ")";
            }
            for (int k = 0; k < 6; k++) {
                int tx = p[0] + (k == 0 ? 1 : k == 1 ? -1 : 0), ty = p[1] + (k == 2 ? 1 : k == 3 ? -1 : 0), tz = p[2] + (k == 4 ? 1 : k == 5 ? -1 : 0);
                if (in(tx, ty, tz) && !seen[i(tx, ty, tz)] && (c[i(tx, ty, tz)] == 0 || c[i(tx, ty, tz)] == 3)) {
                    seen[i(tx, ty, tz)] = true;
                    q.add(new int[]{tx, ty, tz});
                }
            }
        }
        return "";
    }

    boolean roofed(int x, int y, int z) {
        for (int t = y + 2; t < ny; t++) {
            if (c[i(x, t, z)] != 0) {
                return true;
            }
        }
        return false;
    }
}
