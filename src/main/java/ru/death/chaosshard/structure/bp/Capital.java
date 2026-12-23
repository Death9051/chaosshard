package ru.death.chaosshard.structure.bp;

import java.util.Random;

/**
 * Столица Лучезарии (Акт 5): город 121×121 за стеной. Ворота на z < 0, от них улица через рыночную площадь к замку.
 * По углам башни с маяками Света, ещё две по бокам и две у ворот; по стене можно пройти кругом.
 * Кварталы: жилые ряды, ремесленники, рынок, казармы с плацем на западе, храм Ордена на востоке, замок на z > 0.
 * Вход в замок закрыт барьером Света, пока горит хоть один маяк. Ставит столицу только Знамение Короны.
 *
 * Метки: beam — маяк на башне; barrier — клетка барьера; king — где ждёт Король; rift — где откроется Разлом;
 * citizen — дом мирного жителя; room — комната (для проверки чертежа, см. {@link BlueprintCheck}).
 */
public final class Capital {

    /** Полуразмер города: наружная грань стены на |x| = H или |z| = H. */
    public static final int H = 60;
    /** Стена занимает |x| от IN + 1 до H; внутри города |x| ≤ IN. */
    static final int IN = 56, WALL_H = 11, TOWER_H = 21;

    static final String BRICK = "minecraft:stonebrick";
    static final String BRICK_M = "minecraft:stonebrick[variant=mossy_stonebrick]";
    static final String BRICK_C = "minecraft:stonebrick[variant=cracked_stonebrick]";
    static final String COBBLE = "minecraft:cobblestone";
    static final String Q = "minecraft:quartz_block";
    static final String Q_LN = "minecraft:quartz_block[variant=lines_y]";
    static final String Q_CH = "minecraft:quartz_block[variant=chiseled]";
    static final String Q_SLAB = "minecraft:stone_slab[variant=quartz,half=bottom]";
    static final String SMOOTH = "minecraft:stone[variant=smooth_andesite]";
    static final String GOLD = "minecraft:gold_block";
    static final String GLASS = "minecraft:stained_glass_pane[color=yellow]";
    static final String BARRIER = "chaosshard:capital_barrier";
    static final String GRASS = "minecraft:grass", GRAVEL = "minecraft:gravel";

    public static Blueprint build(Random r) {
        Blueprint b = new Blueprint("capital");
        b.clearTo = 60;
        b.banner = "YELLOW";
        ground(b, r);
        walls(b, r);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                corner(b, sx, sz, r);
            }
            side(b, sx, r);
            gateTower(b, sx, r);
        }
        gate(b);
        plaza(b);
        lots(b, r);
        west(b);
        east(b);
        lamps(b);
        CapitalCastle.build(b, r);
        watch(b);
        // опоры под всё, кроме подземелья: там своя кладка до пола
        for (long k : new java.util.ArrayList<>(b.blocks.keySet())) {
            int x = Blueprint.kx(k), z = Blueprint.kz(k);
            if (Blueprint.ky(k) == -1) {
                b.footings.put(Blueprint.key(x, b.has(x, -5, z) ? -5 : -1, z), COBBLE);
            }
        }
        return b;
    }

    /** Мостовые и дворы. */
    static void ground(Blueprint b, Random r) {
        for (int x = -H; x <= H; x++) {
            for (int z = -H; z <= H; z++) {
                b.set(x, -1, z, COBBLE);
                int ax = Math.abs(x);
                boolean avenue = ax <= 3 && z < CapitalCastle.EZ0;
                boolean street = z >= -45 && z <= -43 || z >= -23 && z <= -20 || z >= 0 && z <= 4
                        || ax >= 53 || z >= 54 || z <= -54 || ax >= 35 && ax <= 36 && z > 4;
                String s;
                if (avenue) {
                    s = ax == 3 ? SMOOTH : Q;
                } else if (street) {
                    int k = r.nextInt(8);
                    s = k == 0 ? BRICK_M : k == 1 ? BRICK_C : k == 2 ? COBBLE : k == 3 ? SMOOTH : BRICK;
                } else {
                    s = r.nextInt(5) == 0 ? GRAVEL : r.nextInt(6) == 0 ? COBBLE : GRASS;
                }
                b.set(x, 0, z, s);
            }
        }
    }

    static String stone(Random r) {
        int k = r.nextInt(14);
        return k == 0 ? BRICK_M : k == 1 ? BRICK_C : BRICK;
    }

    /** Стена в четыре блока, сплошная; по верху ход в два блока между зубцами и перилами. */
    static void walls(Blueprint b, Random r) {
        for (int x = -H; x <= H; x++) {
            for (int z = -H; z <= H; z++) {
                int m = Math.max(Math.abs(x), Math.abs(z));
                if (m <= IN) {
                    continue;
                }
                for (int y = 0; y <= WALL_H; y++) {
                    b.set(x, y, z, y == WALL_H ? (m == H || m == IN + 1 ? Q : SMOOTH) : stone(r));
                }
                if (m == H) {
                    b.set(x, WALL_H + 1, z, BRICK);
                    if (((x + z) & 1) == 0) {
                        b.set(x, WALL_H + 2, z, BRICK);
                    }
                } else if (m == IN + 1) {
                    b.set(x, WALL_H + 1, z, "minecraft:cobblestone_wall");
                }
            }
        }
        for (int t = -45; t <= 45; t += 9) {
            b.set(t, WALL_H + 2, IN + 1, "minecraft:torch");
            b.set(-IN - 1, WALL_H + 2, t, "minecraft:torch");
            b.set(IN + 1, WALL_H + 2, t, "minecraft:torch");
            if (Math.abs(t) > 12) {
                b.set(t, WALL_H + 2, -IN - 1, "minecraft:torch");
            }
        }
    }

    /**
     * Башня: комната внизу, комната на уровне хода по стене, площадка наверху. Лестница в (lx, lz).
     * doors: x, y, z, dir для каждой двери.
     */
    static void tower(Blueprint b, int cx, int cz, int rad, int top, int lx, int lz, int ldir, int[][] doors, Random r) {
        for (int x = cx - rad; x <= cx + rad; x++) {
            for (int z = cz - rad; z <= cz + rad; z++) {
                boolean ex = Math.abs(x - cx) == rad, ez = Math.abs(z - cz) == rad;
                b.set(x, -1, z, COBBLE);
                for (int y = 0; y <= top; y++) {
                    if (y == 0 || y == WALL_H || y == top) {
                        b.set(x, y, z, y == 0 ? BRICK : ex || ez || y == top ? Q : "minecraft:planks[variant=dark_oak]");
                    } else if (ex && ez) {
                        b.set(x, y, z, Q_LN);
                    } else if (ex || ez) {
                        boolean win = (x == cx || z == cz) && (y == 5 || y == 6 || y == WALL_H + 4 || y == WALL_H + 5);
                        b.set(x, y, z, win ? GLASS : stone(r));
                    } else {
                        b.clear(x, y, z);
                    }
                }
                b.clear(x, top + 1, z);
                b.clear(x, top + 2, z);
                if (ex || ez) {
                    b.set(x, top + 1, z, BRICK);
                    if (((x + z) & 1) == 0) {
                        b.set(x, top + 2, z, BRICK);
                    }
                }
            }
        }
        String f = Blueprint.face(ldir);
        for (int y = 1; y < top; y++) {
            b.set(lx, y, lz, "minecraft:ladder[facing=" + f + "]");
        }
        b.set(lx, top, lz, "minecraft:trapdoor[facing=" + f + ",half=top,open=false]");
        for (int[] d : doors) {
            b.door(d[0], d[1], d[2], d[3], "dark_oak");
        }
        b.torch(cx - rad + 1, 4, cz + 1, 3);
        b.torch(cx - rad + 1, WALL_H + 4, cz + 1, 3);
        b.torch(cx + rad - 1, 4, cz + 1, 1);
        b.torch(cx + rad - 1, WALL_H + 4, cz + 1, 1);
        b.mark(cx, 1, cz, "room");
        b.mark(cx, WALL_H + 1, cz, "room");
    }

    /** Угловая башня с маяком Света. */
    static void corner(Blueprint b, int sx, int sz, Random r) {
        int cx = sx * H, cz = sz * H, rad = 5;
        int in = sx > 0 ? 1 : 3, inz = sz > 0 ? 2 : 0;
        tower(b, cx, cz, rad, TOWER_H, cx + sx * (rad - 1), cz, in, new int[][]{
                {cx - sx * rad, 1, sz * IN, in},                       // из города
                {cx - sx * rad, WALL_H + 1, sz * (H - 1), in},         // на стену вдоль x
                {sx * (H - 1), WALL_H + 1, cz - sz * rad, inz}}, r);   // на стену вдоль z
        b.set(cx, TOWER_H + 1, cz, Q_CH);
        b.mark(cx, TOWER_H + 2, cz, "beam");
        b.guard(cx + 2, TOWER_H + 1, cz + 2, "order_guard");
        b.guard(cx - 2, TOWER_H + 1, cz - 2, "order_guard");
        // у маяка светло: светильники в углах площадки
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dz = -1; dz <= 1; dz += 2) {
                b.set(cx + dx * rad, TOWER_H + 3, cz + dz * rad, "minecraft:glowstone");
                b.set(cx + dx * rad, TOWER_H + 2, cz + dz * rad, BRICK);
            }
        }
    }

    /** Боковая башня посередине стены. */
    static void side(Blueprint b, int sx, Random r) {
        int cx = sx * H, rad = 4, in = sx > 0 ? 1 : 3;
        tower(b, cx, 0, rad, 18, cx + sx * (rad - 1), 0, in, new int[][]{
                {cx - sx * rad, 1, 0, in},
                {sx * (H - 1), WALL_H + 1, -rad, 2},
                {sx * (H - 1), WALL_H + 1, rad, 0}}, r);
        b.guard(cx - sx, 19, 1, "city_watch");
    }

    /** Башня у ворот. */
    static void gateTower(Blueprint b, int sx, Random r) {
        int cx = sx * 8, cz = -H, rad = 4;
        tower(b, cx, cz, rad, 18, cx, cz - rad + 1, 0, new int[][]{
                {cx, 1, cz + rad, 0},
                {cx - rad, WALL_H + 1, -H + 1, 1},
                {cx + rad, WALL_H + 1, -H + 1, 3}}, r);
        b.set(cx - 2, 9, -H - rad - 1, "minecraft:wall_banner[facing=north]");
        b.set(cx + 2, 9, -H - rad - 1, "minecraft:wall_banner[facing=north]");
        b.guard(cx + sx, 19, -H + 1, "city_watch");
    }

    /** Проезд под стеной. */
    static void gate(Blueprint b) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -H; z < -IN; z++) {
                b.set(x, 0, z, Q);
                for (int y = 1; y <= 6; y++) {
                    b.clear(x, y, z);
                }
            }
            b.set(x, 7, -H, Q_CH);
            b.set(x, 6, -H + 1, "minecraft:iron_bars");
        }
        for (int z = -H; z < -IN; z++) {
            b.set(0, 7, z, "minecraft:glowstone");
        }
    }

    static void lamp(Blueprint b, int x, int z) {
        b.set(x, 1, z, "minecraft:cobblestone_wall");
        b.set(x, 2, z, "minecraft:cobblestone_wall");
        b.set(x, 3, z, "minecraft:glowstone");
    }

    /** Рыночная площадь: фонтан посередине улицы, прилавки. */
    static void plaza(Blueprint b) {
        for (int x = -15; x <= 15; x++) {
            for (int z = -32; z <= -11; z++) {
                b.set(x, 0, z, (x + 64) % 5 == 4 || (z + 64) % 5 == 2 ? SMOOTH : Q);
            }
        }
        b.disc(0, 0, -22, 4.3, SMOOTH);
        b.disc(0, 1, -22, 3.3, "minecraft:water");
        b.ring(0, 1, -22, 4.3, Q);
        for (int y = 1; y <= 4; y++) {
            b.set(0, y, -22, y == 4 ? GOLD : Q_LN);
        }
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            b.set(d[0], 1, -22 + d[1], Q);
        }
        String[] color = {"red", "yellow", "green", "blue", "orange", "purple", "lime", "cyan"};
        String[] goods = {"minecraft:melon_block", "minecraft:hay_block", "minecraft:wool[color=blue]", "minecraft:pumpkin[facing=north]",
                "minecraft:bookshelf", "minecraft:cauldron[level=3]", "minecraft:log[variant=birch,axis=y]", "minecraft:wool[color=red]"};
        int i = 0;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int z : new int[]{-30, -26, -17, -13}) {
                Blueprint s = CapitalHouses.stall(color[i], goods[i]);
                if (i % 2 == 1) {
                    s.marks.clear();
                }
                b.stamp(s, sx * 11, 0, z, z < -22 ? 2 : 0);
                i++;
            }
            lamp(b, sx * 6, -28);
            lamp(b, sx * 6, -16);
        }
    }

    /** Участки 9×9: ряды A–E вдоль трёх улиц. */
    static void lots(Blueprint b, Random r) {
        int[] rows = {-50, -38, -28, -15, -5}, turn = {2, 0, 2, 0, 2};
        int[] xs = {10, 21, 32, 43};
        int n = 0;
        for (int row = 0; row < rows.length; row++) {
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int c = 0; c < xs.length; c++) {
                    int x = sx * xs[c], z = rows[row];
                    if (c == 0 && (row == 2 || row == 3)) {
                        continue; // площадь
                    }
                    String key = row + (sx < 0 ? "w" : "e") + c;
                    String[] p = CapitalHouses.PAL[(n * 5 + row) % CapitalHouses.PAL.length];
                    boolean chest = n % 2 == 0;
                    Blueprint h;
                    switch (key) {
                        // ремесленный квартал: запад, ряды у ворот
                        case "0w0": h = CapitalHouses.stable(); break;
                        case "1w1": h = CapitalHouses.smithy(); break;
                        case "1w2": h = CapitalHouses.warehouse(); break;
                        case "0w2": h = CapitalHouses.warehouse(); break;
                        case "1w3": h = CapitalHouses.smithy(); break;
                        // таверна занимает два участка у ворот
                        case "0e0": b.stamp(CapitalHouses.tavern(), 16, 0, z, 2); n++; continue;
                        case "0e1": continue;
                        // лавки у площади
                        case "1w0": h = CapitalHouses.shop(r, p, 0, true); break;
                        case "1e0": h = CapitalHouses.shop(r, p, 3, false); break;
                        case "2e1": h = CapitalHouses.shop(r, p, 1, true); break;
                        case "3w1": h = CapitalHouses.shop(r, p, 2, false); break;
                        case "3e1": h = CapitalHouses.shop(r, p, 4, true); break;
                        // скверы
                        case "2w3": case "3e3": case "4e2": park(b, x, z); n++; continue;
                        default:
                            h = n % 3 == 0 ? CapitalHouses.twoStorey(r, p, chest) : n % 3 == 1 ? CapitalHouses.cottage(r, p, chest) : CapitalHouses.tall(r, p, chest);
                    }
                    if (n % 4 == 3) {
                        h.marks.removeIf(m -> m.kind.equals("citizen"));   // хозяин на рынке
                    }
                    b.stamp(h, x, 0, z, turn[row]);
                    n++;
                }
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int z = -50; z <= -4; z += 9) {
                CapitalHouses.tree(b, sx * 50, 1, z, 5);
            }
        }
    }

    static void park(Blueprint b, int cx, int cz) {
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                b.set(cx + x, 0, cz + z, x == 0 || z == 0 ? GRAVEL : GRASS);
                if (x != 0 && z != 0 && (x + z * 3 & 3) == 0 && Math.abs(x) != 3) {
                    b.set(cx + x, 1, cz + z, (x & 1) == 0 ? "minecraft:red_flower[type=poppy]" : "minecraft:yellow_flower[type=dandelion]");
                }
            }
        }
        // колодец
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                b.set(cx + x, 1, cz + z, x == 0 && z == 0 ? "minecraft:water" : COBBLE);
                if (x != 0 && z != 0) {
                    b.set(cx + x, 2, cz + z, "minecraft:cobblestone_wall");
                }
                b.set(cx + x, 3, cz + z, "minecraft:wooden_slab[variant=spruce,half=bottom]");
            }
        }
        CapitalHouses.tree(b, cx - 3, 1, cz + 3, 5);
        CapitalHouses.tree(b, cx + 3, 1, cz - 3, 5);
    }

    /** Запад: казарма и плац с чучелами. */
    static void west(Blueprint b) {
        b.stamp(CapitalHouses.barracks(), -45, 0, 17, 0);
        for (int x = -51; x <= -38; x++) {
            for (int z = 29; z <= 51; z++) {
                b.set(x, 0, z, "minecraft:dirt[variant=coarse_dirt]");
                boolean edge = x == -51 || x == -38 || z == 29 || z == 51;
                if (edge) {
                    b.set(x, 1, z, x == -44 || x == -45 ? "minecraft:spruce_fence_gate[facing=south]" : "minecraft:spruce_fence");
                }
            }
        }
        for (int z = 33; z <= 47; z += 7) {
            for (int x = -48; x <= -41; x += 7) {
                b.set(x, 1, z, "minecraft:spruce_fence");
                b.set(x, 2, z, "minecraft:hay_block");
                b.set(x, 3, z, "minecraft:pumpkin[facing=south]");
            }
        }
        b.guard(-45, 1, 36, "city_watch");
        b.guard(-44, 1, 43, "city_watch");
    }

    /** Восток: храм Ордена и его садик. */
    static void east(Blueprint b) {
        b.stamp(CapitalHouses.temple(), 45, 0, 21, 0);
        for (int x = 39; x <= 51; x++) {
            for (int z = 37; z <= 51; z++) {
                b.set(x, 0, z, x == 45 || z == 44 ? GRAVEL : GRASS);
            }
        }
        for (int[] t : new int[][]{{41, 40}, {49, 40}, {41, 48}, {49, 48}}) {
            CapitalHouses.tree(b, t[0], 1, t[1], 6);
        }
        // памятник павшим
        b.set(45, 1, 44, Q);
        b.set(45, 2, 44, Q_LN);
        b.set(45, 3, 44, Q_LN);
        b.set(45, 4, 44, GOLD);
    }

    static void lamps(Blueprint b) {
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int z : new int[]{-53, -46, -41, -35, -8, -3}) {
                lamp(b, sx * 5, z);
            }
            for (int x = 15; x <= 50; x += 11) {
                for (int z : new int[]{-43, -23, 0}) {
                    lamp(b, sx * (x + 1), z);
                }
            }
            for (int z = 10; z <= 50; z += 10) {
                lamp(b, sx * 36, z);
                lamp(b, sx * 53, z);
            }
            for (int x = 10; x <= 50; x += 13) {
                lamp(b, sx * x, 55);
            }
            for (int z = -48; z <= -10; z += 13) {
                lamp(b, sx * 53, z);
            }
        }
    }

    /** Городская стража на улицах; королевскую гвардию расставляет замок, рыцарей Ордена — башни и храм. */
    static void watch(Blueprint b) {
        int[][] posts = {{-2, -52}, {2, -52}, {0, -44}, {-26, -44}, {26, -44}, {-7, -22}, {7, -22}, {-48, 2}, {48, 2}};
        for (int[] p : posts) {
            b.guard(p[0], 1, p[1], "city_watch");
        }
        b.guard(0, 1, -36, "order_captain");
        b.guard(-2, 1, 2, "royal_guard");
        b.guard(2, 1, 2, "royal_guard");
    }

    private Capital() {
    }
}
