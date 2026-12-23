package ru.death.chaosshard.structure.bp;

import java.util.Random;

/**
 * Здания столицы. Каждое собирается отдельно: вход с севера (z < 0), центр в (0, 0), пол на уровне мостовой.
 * Чердаков-пустот нет: верхний этаж открыт до самой кровли.
 */
final class CapitalHouses {

    static final String AIR = Blueprint.AIR;
    static final String COBBLE = "minecraft:cobblestone", BRICK = "minecraft:stonebrick", PANE = "minecraft:glass_pane";
    static final String FENCE = "minecraft:spruce_fence", SHELF = "minecraft:bookshelf", TABLE = "minecraft:crafting_table";

    /** Стены, каркас, цоколь, ступени кровли, доски кровли, порода двери, ступени лестницы. */
    static final String[][] PAL = {
            {"minecraft:planks[variant=spruce]", "minecraft:log[variant=spruce,axis=y]", COBBLE, "minecraft:dark_oak_stairs", "minecraft:planks[variant=dark_oak]", "spruce", "minecraft:spruce_stairs"},
            {"minecraft:stained_hardened_clay[color=white]", "minecraft:log2[variant=dark_oak,axis=y]", COBBLE, "minecraft:brick_stairs", "minecraft:brick_block", "dark_oak", "minecraft:dark_oak_stairs"},
            {"minecraft:brick_block", "minecraft:stonebrick", BRICK, "minecraft:spruce_stairs", "minecraft:planks[variant=spruce]", "oak", "minecraft:oak_stairs"},
            {"minecraft:planks[variant=birch]", "minecraft:log[variant=oak,axis=y]", COBBLE, "minecraft:spruce_stairs", "minecraft:planks[variant=spruce]", "birch", "minecraft:birch_stairs"},
            {"minecraft:sandstone[type=smooth_sandstone]", "minecraft:log[variant=oak,axis=y]", BRICK, "minecraft:brick_stairs", "minecraft:brick_block", "oak", "minecraft:oak_stairs"},
            {"minecraft:stonebrick", "minecraft:quartz_block[variant=lines_y]", BRICK, "minecraft:dark_oak_stairs", "minecraft:planks[variant=dark_oak]", "dark_oak", "minecraft:dark_oak_stairs"}};

    static final String FLOOR = "minecraft:planks[variant=oak]";

    /** Коробка из s этажей с двускатной крышей (конёк вдоль x) и дверью в середине северной стены. */
    static void shell(Blueprint b, int hw, int hd, int s, String[] p) {
        int top = 4 * s - 1;
        for (int x = -hw; x <= hw; x++) {
            for (int z = -hd; z <= hd; z++) {
                boolean ex = Math.abs(x) == hw, ez = Math.abs(z) == hd;
                b.set(x, 0, z, ex || ez ? p[2] : FLOOR);
                for (int y = 1; y <= top; y++) {
                    if (ex && ez) {
                        b.set(x, y, z, p[1]);
                    } else if (ex || ez) {
                        boolean win = y % 4 == 2 && (ex ? Math.abs(z) == Math.max(1, hd - 2) : Math.abs(x) == Math.max(1, hw - 2));
                        b.set(x, y, z, y == 1 ? p[2] : y % 4 == 0 ? p[4] : win ? PANE : p[0]);
                    } else {
                        b.set(x, y, z, y % 4 == 0 ? FLOOR : AIR);
                    }
                }
            }
        }
        // кровля: ряд ступеней за рядом, щипцы заложены, внутри открыто
        for (int k = 0; k <= hd + 1; k++) {
            int o = hd + 1 - k, y = top + k;
            for (int x = -hw - 1; x <= hw + 1; x++) {
                if (o == 0) {
                    b.set(x, y, 0, p[4]);
                } else {
                    b.set(x, y, -o, p[3] + "[facing=south]");
                    b.set(x, y, o, p[3] + "[facing=north]");
                }
            }
            if (k > 0) {
                for (int z = -o + 1; z < o; z++) {
                    b.set(-hw, y, z, p[0]);
                    b.set(hw, y, z, p[0]);
                    for (int x = -hw + 1; x < hw; x++) {
                        b.clear(x, y, z);
                    }
                }
            }
        }
        b.door(0, 1, -hd, 2, p[5]);
        // факелы на боковых стенах каждого этажа
        for (int f = 0; f < s; f++) {
            b.torch(-hw + 1, f * 4 + 3, 0, 3);
            b.torch(hw - 1, f * 4 + 3, 0, 1);
            b.mark(0, f * 4 + 1, 0, "room");
        }
        b.mark(0, 1, 1, "citizen");
    }

    static void chimney(Blueprint b, int hw, int hd, int s, int z) {
        for (int y = 0; y <= 4 * s + hd + 2; y++) {
            b.set(hw + 1, y, z, "minecraft:brick_block");
        }
    }

    static void table(Blueprint b, int x, int y, int z) {
        b.set(x, y, z, FENCE);
        b.set(x, y + 1, z, "minecraft:wooden_pressure_plate");
    }

    /** Домик в одну комнату. */
    static Blueprint cottage(Random r, String[] p, boolean chest) {
        Blueprint b = new Blueprint("cottage");
        shell(b, 3, 3, 1, p);
        b.bed(-2, 1, 1, 0);
        b.set(2, 1, 2, "minecraft:furnace[facing=west]");
        b.set(2, 1, 1, TABLE);
        table(b, 2, 1, -2);
        if (chest) {
            b.chest(-1, 1, 2, 2, "capital_house");
        }
        chimney(b, 3, 3, 1, 2);
        return b;
    }

    /** Двухэтажный дом: внизу очаг и стол, наверху спальня. */
    static Blueprint twoStorey(Random r, String[] p, boolean chest) {
        Blueprint b = new Blueprint("two_storey");
        shell(b, 4, 4, 2, p);
        b.flight(-2, 1, 3, 3, 4, 1, p[6], p[4]);
        b.set(3, 1, 3, SHELF);
        b.set(3, 1, 1, "minecraft:furnace[facing=west]");
        b.set(3, 1, -1, TABLE);
        table(b, -2, 1, -1);
        b.set(-3, 1, -1, p[6] + "[facing=west]");
        // перила у проёма и спальня
        for (int x = -2; x <= 0; x++) {
            b.set(x, 5, 2, FENCE);
        }
        b.bed(-3, 5, -2, 2);
        b.bed(3, 5, -2, 2);
        b.set(-2, 5, -3, SHELF);
        if (chest) {
            b.chest(2, 5, -3, 0, "capital_house");
        }
        b.set(0, 5, -1, "minecraft:carpet[color=red]");
        b.set(1, 5, -1, "minecraft:carpet[color=red]");
        chimney(b, 4, 4, 2, 1);
        return b;
    }

    /** Узкий трёхэтажный дом: марши по разным стенам. */
    static Blueprint tall(Random r, String[] p, boolean chest) {
        Blueprint b = new Blueprint("tall");
        shell(b, 3, 4, 3, p);
        b.flight(-2, 1, -2, 0, 4, 1, p[6], p[4]);
        b.flight(2, 5, -2, 0, 4, 1, p[6], p[4]);
        // окна за маршами закладываются, факелы переносятся
        for (int z = -2; z <= 2; z += 4) {
            b.set(-3, 2, z, p[0]);
            b.set(3, 6, z, p[0]);
        }
        b.set(2, 1, 3, TABLE);
        b.set(2, 1, 2, "minecraft:furnace[facing=west]");
        b.set(1, 1, 3, SHELF);
        table(b, 2, 1, -2);
        b.bed(0, 5, 2, 0);
        b.set(-2, 5, 3, SHELF);
        b.bed(-2, 9, 2, 0);
        b.set(0, 9, 3, SHELF);
        if (chest) {
            b.chest(-2, 9, -3, 0, "capital_house");
        }
        b.torch(-2, 7, -3, 0);
        b.torch(2, 3, 0, 1);
        return b;
    }

    /** Дом с лавкой: прилавок внизу, жильё наверху, навес над входом. */
    static Blueprint shop(Random r, String[] p, int ware, boolean chest) {
        Blueprint b = new Blueprint("shop");
        shell(b, 4, 4, 2, p);
        b.flight(-2, 1, 3, 3, 4, 1, p[6], p[4]);
        for (int x = -2; x <= 3; x++) {
            b.set(x, 1, 0, p[6] + "[facing=south,half=top]");
        }
        b.marks.removeIf(m -> m.kind.equals("room") && m.y == 1);
        b.mark(0, 1, 1, "room");
        String[] goods = {"minecraft:hay_block", SHELF, "minecraft:cauldron[level=3]", "minecraft:melon_block", "minecraft:wool[color=blue]"};
        b.set(3, 1, 2, goods[ware]);
        b.set(3, 2, 2, goods[ware].contains("cauldron") ? AIR : goods[ware]);
        b.set(3, 1, 3, goods[ware]);
        if (ware == 0) {
            b.set(3, 1, 1, "minecraft:furnace[facing=west]");
        } else if (ware == 2) {
            b.set(3, 1, 1, "minecraft:brewing_stand");
        }
        for (int x = -2; x <= 0; x++) {
            b.set(x, 5, 2, FENCE);
        }
        b.bed(-3, 5, -2, 2);
        b.set(3, 5, -3, SHELF);
        b.set(3, 5, -2, TABLE);
        if (chest) {
            b.chest(2, 5, -3, 0, "capital_house");
        }
        String[] cloth = {"yellow", "blue", "green", "red", "white"};
        for (int x = -3; x <= 3; x++) {
            b.set(x, 4, -5, "minecraft:wool[color=" + ((x & 1) == 0 ? cloth[ware] : "white") + "]");
        }
        return b;
    }

    /** Кузница: рабочий двор под навесом и комната мастера. */
    static Blueprint smithy() {
        Blueprint b = new Blueprint("smithy");
        String[] p = PAL[2];
        shell(b, 4, 4, 1, p);
        // северная половина открыта: опоры вместо стены
        for (int x = -3; x <= 3; x++) {
            for (int y = 1; y <= 3; y++) {
                b.clear(x, y, -4);
            }
        }
        for (int z = -3; z <= -1; z++) {
            for (int y = 1; y <= 3; y++) {
                b.clear(-4, y, z);
                b.clear(4, y, z);
            }
        }
        for (int x = -3; x <= 3; x++) {
            for (int y = 1; y <= 7; y++) {
                if (y <= 3 + 4) {
                    b.set(x, y, 0, p[0]);
                }
            }
        }
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= -1; z++) {
                b.set(x, 0, z, COBBLE);
            }
        }
        b.door(0, 1, 0, 2, p[5]);
        b.set(-3, 1, -1, "minecraft:furnace[facing=north]");
        b.set(-2, 1, -1, "minecraft:furnace[facing=north]");
        b.set(3, 1, -1, "minecraft:cauldron[level=3]");
        b.set(2, 1, -2, "minecraft:anvil[facing=east]");
        b.set(-2, 1, -3, COBBLE);
        b.torch(1, 2, -1, 2);
        b.bed(-3, 1, 2, 0);
        b.chest(3, 1, 3, 1, "capital_armory");
        b.set(2, 1, 3, TABLE);
        b.torch(-3, 3, 1, 3);
        b.torch(3, 3, 1, 1);
        b.marks.removeIf(m -> m.kind.equals("room") || m.kind.equals("citizen"));
        b.mark(0, 1, 2, "room");
        b.mark(1, 1, 2, "citizen");
        return b;
    }

    /** Конюшня: стойла за калитками, сеновал. */
    static Blueprint stable() {
        Blueprint b = new Blueprint("stable");
        String[] p = PAL[0];
        shell(b, 4, 4, 1, p);
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                b.set(x, 0, z, "minecraft:dirt[variant=coarse_dirt]");
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int z = -2; z <= 2; z++) {
                b.set(sx, 1, z, z % 2 == 0 ? "minecraft:spruce_fence_gate[facing=east]" : FENCE);
            }
            for (int x = 2; x <= 3; x++) {
                b.set(sx * x, 1, -1, FENCE);
                b.set(sx * x, 1, 1, FENCE);
            }
            b.set(sx * 3, 1, 0, "minecraft:cauldron[level=3]");
            b.set(sx * 3, 1, 3, "minecraft:hay_block");
        }
        b.set(3, 2, 3, "minecraft:hay_block");
        return b;
    }

    /** Склад: ряды бочек и тюков. */
    static Blueprint warehouse() {
        Blueprint b = new Blueprint("warehouse");
        String[] p = PAL[5];
        shell(b, 4, 4, 1, p);
        for (int z = -2; z <= 3; z++) {
            for (int sx = -1; sx <= 1; sx += 2) {
                String g = (z & 1) == 0 ? "minecraft:log[variant=spruce,axis=z]" : "minecraft:hay_block";
                b.set(sx * 3, 1, z, g);
                if (z != 0) {
                    b.set(sx * 3, 2, z, (z & 1) == 0 ? "minecraft:planks[variant=spruce]" : g);
                }
            }
        }
        b.set(-1, 1, 3, "minecraft:wool[color=brown]");
        b.chest(0, 1, 3, 2, "capital_house");
        b.chest(1, 1, 3, 2, "capital_house");
        return b;
    }

    /** Таверна на два участка: зал со стойкой, наверху комнаты постояльцев. */
    static Blueprint tavern() {
        Blueprint b = new Blueprint("tavern");
        String[] p = PAL[1];
        shell(b, 9, 4, 2, p);
        b.flight(-7, 1, 3, 3, 4, 1, p[6], p[4]);
        // стойка
        for (int z = -1; z <= 3; z++) {
            b.set(5, 1, z, p[6] + "[facing=east,half=top]");
        }
        b.set(8, 1, 3, "minecraft:furnace[facing=west]");
        b.set(8, 1, 2, "minecraft:cauldron[level=3]");
        b.set(8, 1, -1, SHELF);
        for (int z = 1; z <= 3; z++) {
            b.set(7, 1, z == 1 ? 3 : z, z == 2 ? AIR : "minecraft:log[variant=oak,axis=z]");
        }
        for (int[] t : new int[][]{{-6, -2}, {-3, -2}, {-5, 1}, {-2, 1}, {2, 2}, {3, -2}}) {
            table(b, t[0], 1, t[1]);
            b.set(t[0] - 1, 1, t[1], p[6] + "[facing=west]");
            b.set(t[0] + 1, 1, t[1], p[6] + "[facing=east]");
        }
        // наверху коридор вдоль z = 1..3 и четыре комнаты у северной стены
        for (int x = -8; x <= 8; x++) {
            for (int y = 5; y <= 8; y++) {
                b.set(x, y, 0, p[0]);
            }
        }
        for (int x = -4; x <= 4; x += 4) {
            for (int z = -3; z <= -1; z++) {
                for (int y = 5; y <= 8 + 3; y++) {
                    if (y - 7 <= 4 - Math.abs(z)) {
                        b.set(x, y, z, p[0]);
                    }
                }
            }
        }
        for (int y = 9; y <= 11; y++) {
            for (int x = -8; x <= 8; x++) {
                b.set(x, y, 0, p[0]);
            }
        }
        for (int i = 0; i < 4; i++) {
            int x = -6 + i * 4;
            b.door(x, 5, 0, 2, p[5]);
            b.bed(x - 1, 5, -2, 2);
            b.set(x + 1, 5, -3, SHELF);
            b.torch(x, 7, -1, 2);
            b.mark(x, 5, -2, "room");
        }
        b.marks.removeIf(m -> m.kind.equals("room") && m.y == 5 && m.z == 0);
        b.mark(0, 5, 2, "room");
        b.torch(-8, 7, 1, 3);
        b.torch(8, 7, 1, 1);
        b.torch(0, 7, 3, 2);
        b.chest(8, 5, 3, 1, "capital_house");
        for (int x = -7; x <= -5; x++) {
            b.set(x, 5, 2, FENCE);
        }
        b.mark(-1, 1, 0, "citizen");
        b.mark(6, 1, 0, "citizen");
        for (int x = -3; x <= 3; x++) {
            b.set(x, 4, -5, p[4]);
        }
        chimney(b, 9, 4, 2, 2);
        return b;
    }

    /** Казарма: койки рядами, оружейная за перегородкой. Полуразмеры 7×9. */
    static Blueprint barracks() {
        Blueprint b = new Blueprint("barracks");
        String[] p = PAL[5];
        shell(b, 7, 9, 1, p);
        // стены повыше: вместо щипца в девять рядов — плоская крыша с зубцами
        b.blocks.keySet().removeIf(k -> Blueprint.ky(k) >= 3);
        for (int x = -7; x <= 7; x++) {
            for (int z = -9; z <= 9; z++) {
                boolean e = Math.abs(x) == 7 || Math.abs(z) == 9;
                for (int y = 3; y <= 5; y++) {
                    b.set(x, y, z, e ? BRICK : AIR);
                }
                b.set(x, 6, z, (Math.abs(x) == 7 || Math.abs(z) == 9) ? BRICK : "minecraft:planks[variant=dark_oak]");
                if (e) {
                    b.set(x, 7, z, ((x + z) & 1) == 0 ? BRICK : "minecraft:stone_slab[variant=stone_brick,half=bottom]");
                }
            }
        }
        for (int z = -7; z <= 1; z += 2) {
            for (int sx = -1; sx <= 1; sx += 2) {
                b.bed(sx * 5, 1, z, sx < 0 ? 1 : 3);
            }
        }
        // оружейная
        for (int x = -6; x <= 6; x++) {
            for (int y = 1; y <= 5; y++) {
                b.set(x, y, 4, BRICK);
            }
        }
        b.door(0, 1, 4, 2, p[5]);
        b.set(-6, 1, 8, "minecraft:anvil[facing=north]");
        b.set(-5, 1, 8, TABLE);
        b.set(6, 1, 6, "minecraft:iron_block");
        b.chest(4, 1, 8, 2, "capital_armory");
        b.chest(6, 1, 8, 1, "capital_armory");
        for (int z = -6; z <= 0; z += 3) {
            b.torch(-6, 4, z, 3);
            b.torch(6, 4, z, 1);
        }
        b.torch(-6, 4, 6, 3);
        b.torch(6, 4, 6, 1);
        for (int z = -8; z <= 3; z++) {
            b.set(0, 1, z, "minecraft:carpet[color=gray]");
        }
        b.marks.removeIf(m -> m.kind.equals("room") || m.kind.equals("citizen"));
        b.mark(0, 1, 0, "room");
        b.mark(0, 1, 6, "room");
        b.guard(-2, 1, -4, "city_watch");
        b.guard(2, 1, 0, "city_watch");
        b.guard(2, 1, 6, "order_captain");
        return b;
    }

    /** Храм Ордена: неф со скамьями, алтарь под витражом, колокольня над входом. Полуразмеры 7×13. */
    static Blueprint temple() {
        Blueprint b = new Blueprint("temple");
        String q = "minecraft:quartz_block", ql = "minecraft:quartz_block[variant=lines_y]";
        String gold = "minecraft:stained_glass_pane[color=yellow]", white = "minecraft:stained_glass_pane[color=white]";
        int hw = 7, hd = 13, top = 8;
        for (int x = -hw; x <= hw; x++) {
            for (int z = -hd; z <= hd; z++) {
                boolean ex = Math.abs(x) == hw, ez = Math.abs(z) == hd;
                b.set(x, 0, z, ex || ez ? BRICK : ((x + z) & 1) == 0 ? q : "minecraft:stone[variant=smooth_andesite]");
                for (int y = 1; y <= top; y++) {
                    if (!ex && !ez) {
                        b.clear(x, y, z);
                    } else {
                        boolean pil = ex && (z + hd) % 4 == 0 || ex && ez;
                        boolean win = ex && (z + hd) % 4 == 2 && y >= 3 && y <= 6;
                        b.set(x, y, z, pil ? ql : win ? (y == 6 ? gold : white) : y == top ? q : BRICK);
                    }
                }
            }
        }
        // кровля вдоль нефа: конёк по z
        for (int k = 0; k <= hw + 1; k++) {
            int o = hw + 1 - k, y = top + k;
            for (int z = -hd; z <= hd; z++) {
                if (o == 0) {
                    b.set(0, y, z, "minecraft:gold_block");
                } else {
                    b.set(-o, y, z, "minecraft:stone_brick_stairs[facing=east]");
                    b.set(o, y, z, "minecraft:stone_brick_stairs[facing=west]");
                }
                if (k > 0) {
                    for (int x = -o + 1; x < o; x++) {
                        b.set(x, y, z, Math.abs(z) == hd ? BRICK : AIR);
                    }
                }
            }
        }
        // роза над алтарём и над входом
        for (int x = -2; x <= 2; x++) {
            for (int y = 7; y <= 11; y++) {
                if (Math.abs(x) + Math.abs(y - 9) <= 2) {
                    b.set(x, y, hd, gold);
                    b.set(x, y, -hd, gold);
                }
            }
        }
        // двойные двери
        b.door(0, 1, -hd, 2, "birch");
        b.door(1, 1, -hd, 2, "birch");
        b.set(0, 3, -hd, q);
        b.set(1, 3, -hd, q);
        // колонны, скамьи, дорожка
        for (int z = -9; z <= 7; z += 4) {
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int y = 1; y <= 11; y++) {
                    b.set(sx * 4, y, z, ql);
                }
                b.torch(sx * 3, 4, z, sx > 0 ? 1 : 3);
            }
        }
        for (int z = -8; z <= 4; z += 3) {
            for (int x = 2; x <= 3; x++) {
                if (b.get(x, 1, z).equals(AIR)) {
                    b.set(x, 1, z, "minecraft:oak_stairs[facing=north]");
                    b.set(-x, 1, z, "minecraft:oak_stairs[facing=north]");
                }
            }
        }
        for (int z = -hd + 1; z <= 7; z++) {
            b.set(0, 1, z, "minecraft:carpet[color=yellow]");
        }
        // алтарь на ступени
        for (int x = -3; x <= 3; x++) {
            for (int z = 9; z <= 12; z++) {
                b.set(x, 1, z, q);
            }
            b.set(x, 1, 8, "minecraft:quartz_stairs[facing=south]");
        }
        b.set(0, 2, 11, "minecraft:gold_block");
        b.set(-1, 2, 11, "minecraft:quartz_block[variant=chiseled]");
        b.set(1, 2, 11, "minecraft:quartz_block[variant=chiseled]");
        b.set(-3, 2, 11, "minecraft:glowstone");
        b.set(3, 2, 11, "minecraft:glowstone");
        // шпиль: сплошной, чтобы внутри не осталось пустоты
        for (int k = 0; k <= 12; k++) {
            int w = k < 6 ? 2 : k < 9 ? 1 : 0;
            for (int x = -w; x <= w; x++) {
                for (int z = -w; z <= w; z++) {
                    b.set(x, top + hw + 1 + k, -hd + 3 + z, k == 12 ? "minecraft:gold_block" : Math.abs(x) == w && Math.abs(z) == w ? ql : q);
                }
            }
        }
        for (int k = 1; k <= 3; k++) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    int y = top + hw + 1 - k;
                    b.set(x, y, -hd + 3 + z, k == 3 ? "minecraft:planks[variant=dark_oak]" : q);
                }
            }
        }
        b.mark(0, 1, 0, "room");
        b.mark(2, 1, 6, "citizen");
        b.guard(-1, 1, -10, "order_guard");
        b.guard(1, 1, 7, "order_captain");
        b.guard(-1, 1, 7, "order_guard");
        b.chest(-2, 2, 12, 2, "capital_library");
        return b;
    }

    /** Торговый прилавок 5×3 под полосатым навесом. */
    static Blueprint stall(String color, String goods) {
        Blueprint b = new Blueprint("stall");
        for (int x = -2; x <= 2; x += 4) {
            for (int z = -1; z <= 1; z += 2) {
                for (int y = 1; y <= 2; y++) {
                    b.set(x, y, z, FENCE);
                }
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -1; z <= 1; z++) {
                b.set(x, 3, z, "minecraft:wool[color=" + ((x & 1) == 0 ? color : "white") + "]");
            }
        }
        for (int x = -1; x <= 1; x++) {
            b.set(x, 1, -1, "minecraft:spruce_stairs[facing=south,half=top]");
        }
        b.set(-1, 1, 1, goods);
        b.set(1, 1, 1, goods);
        b.mark(0, 1, 0, "citizen");
        return b;
    }

    static void tree(Blueprint b, int x, int y, int z, int h) {
        String leaf = "minecraft:leaves[variant=oak,decayable=false,check_decay=false]";
        for (int k = h - 2; k <= h + 1; k++) {
            int w = k >= h ? 1 : 2;
            for (int dx = -w; dx <= w; dx++) {
                for (int dz = -w; dz <= w; dz++) {
                    if (Math.abs(dx) != w || Math.abs(dz) != w) {
                        b.setIfEmpty(x + dx, y + k, z + dz, leaf);
                    }
                }
            }
        }
        for (int k = 0; k < h; k++) {
            b.set(x, y + k, z, "minecraft:log[variant=oak,axis=y]");
        }
        b.set(x, y - 1, z, "minecraft:dirt");
    }

    private CapitalHouses() {
    }
}
