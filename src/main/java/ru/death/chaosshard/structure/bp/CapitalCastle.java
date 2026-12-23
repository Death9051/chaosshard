package ru.death.chaosshard.structure.bp;

import java.util.Random;

/**
 * Королевский замок: двор за внутренней стеной, здание на цоколе в три блока, два этажа, четыре башни, темница.
 * Нижний пол на y = F, верхний на y = F2, крыша крыльев на y = ROOF. Тронный зал открыт от пола до купола.
 * Единственный вход закрыт барьером Света.
 */
final class CapitalCastle {

    static final int F = 3, F2 = 9, ROOF = 17, HALL_ROOF = 24, W = 20, Z0 = 16, Z1 = 50, HX = 10, HZ = 24;
    /** Внутренняя стена: |x| = 33..34, z = 5..6 и 52..53. */
    static final int EX = 34, EZ0 = 5, EZ1 = 53, EH = 8;

    static final String BRICK = Capital.BRICK, Q = Capital.Q, QL = Capital.Q_LN, QC = Capital.Q_CH, AIR = Blueprint.AIR, GLASS = Capital.GLASS;
    static final String BLUE = "minecraft:concrete[color=blue]", WOOD = "minecraft:planks[variant=dark_oak]", SHELF = "minecraft:bookshelf";
    static final String SB = "minecraft:stone_brick_stairs", QS = "minecraft:quartz_stairs", DO = "minecraft:dark_oak_stairs", FENCE = "minecraft:dark_oak_fence";

    static void build(Blueprint b, Random r) {
        court(b, r);
        body(b, r);
        for (int sx = -1; sx <= 1; sx += 2) {
            tower(b, sx, 20);
            tower(b, sx, 46);
        }
        entrance(b);
        hall(b);
        stairs(b);
        ground(b);
        upper(b);
        dungeon(b, r);
    }

    static String stone(Random r) {
        int k = r.nextInt(12);
        return k == 0 ? Capital.BRICK_M : k == 1 ? Capital.BRICK_C : BRICK;
    }

    /** Двор: внутренняя стена с воротами, сад, дорожка, фонтаны. */
    static void court(Blueprint b, Random r) {
        for (int x = -EX; x <= EX; x++) {
            for (int z = EZ0; z <= EZ1; z++) {
                boolean wall = Math.abs(x) >= EX - 1 || z <= EZ0 + 1 || z >= EZ1 - 1;
                boolean outer = Math.abs(x) == EX || z == EZ0 || z == EZ1;
                b.set(x, 0, z, wall ? BRICK : Math.abs(x) <= 4 ? Q : "minecraft:grass");
                if (!wall) {
                    continue;
                }
                for (int y = 1; y <= EH; y++) {
                    b.set(x, y, z, y == EH ? Q : stone(r));
                }
                if (outer && ((x + z) & 1) == 0) {
                    b.set(x, EH + 1, z, BRICK);
                }
            }
        }
        // ворота двора и две сторожки-столпа
        for (int z = EZ0; z <= EZ0 + 1; z++) {
            for (int x = -3; x <= 3; x++) {
                for (int y = 1; y <= 5; y++) {
                    b.clear(x, y, z);
                }
                b.set(x, 0, z, Q);
                b.set(x, 6, z, QC);
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int x = 4; x <= 7; x++) {
                for (int z = EZ0 - 1; z <= EZ0 + 2; z++) {
                    for (int y = 1; y <= 12; y++) {
                        b.set(sx * x, y, z, (x == 4 || x == 7) && (z == EZ0 - 1 || z == EZ0 + 2) ? QL : y == 12 ? Q : BRICK);
                    }
                    if ((x == 4 || x == 7) && (z == EZ0 - 1 || z == EZ0 + 2)) {
                        b.set(sx * x, 13, z, BLUE);
                    }
                }
            }
            b.set(sx * 5, 8, EZ0 - 2, "minecraft:wall_banner[facing=north]");
            b.set(sx * 6, 8, EZ0 - 2, "minecraft:wall_banner[facing=north]");
        }
        // сад: деревья, живая изгородь, фонтан, фонари
        String hedge = "minecraft:leaves[variant=oak,decayable=false,check_decay=false]";
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int x = 9; x <= 27; x++) {
                if (x % 6 != 0) {
                    b.set(sx * x, 1, 8, hedge);
                    b.set(sx * x, 1, 14, hedge);
                }
            }
            b.disc(sx * 14, 0, 11, 2.3, Q);
            b.ring(sx * 14, 1, 11, 2.3, Capital.Q_SLAB);
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                b.set(sx * 14 + d[0], 1, 11 + d[1], "minecraft:water");
            }
            b.set(sx * 14, 1, 11, QL);
            b.set(sx * 14, 2, 11, Capital.GOLD);
            CapitalHouses.tree(b, sx * 22, 1, 11, 5);
            CapitalHouses.tree(b, sx * 30, 1, 11, 6);
            for (int z = 26; z <= 40; z += 7) {
                CapitalHouses.tree(b, sx * 28, 1, z, 5);
            }
            for (int z = 9; z <= 13; z += 4) {
                Capital.lamp(b, sx * 6, z);
            }
            for (int z = 18; z <= 48; z += 6) {
                b.set(sx * 31, 0, z, Q);
                b.set(sx * 31, 1, z, z % 12 == 0 ? "minecraft:red_flower[type=poppy]" : "minecraft:yellow_flower[type=dandelion]");
                b.set(sx * 31, 0, z, "minecraft:grass");
                Capital.lamp(b, sx * 24, z + 2 > 24 && z + 2 < 42 ? z + 2 : 27);
            }
            b.guard(sx * 5, 1, 9, "royal_guard");
        }
        b.guard(30, 1, 34, "royal_guard");
        b.guard(-30, 1, 34, "royal_guard");
    }

    /** Коробка: цоколь, наружные стены, перегородки, перекрытия, крыша. */
    static void body(Blueprint b, Random r) {
        for (int x = -W; x <= W; x++) {
            for (int z = Z0; z <= Z1; z++) {
                boolean shell = Math.abs(x) == W || z == Z0 || z == Z1;
                boolean hallCol = Math.abs(x) < HX && z > HZ && z < Z1;          // нутро тронного зала
                boolean hallWall = Math.abs(x) == HX && z >= HZ || Math.abs(x) <= HX && (z == HZ || z == Z1);
                boolean part = Math.abs(x) == HX || Math.abs(x) < HX && z == HZ
                        || Math.abs(x) > HX && (z == 33 || z == 41);
                for (int y = 0; y < F; y++) {
                    b.set(x, y, z, shell ? stone(r) : BRICK);
                }
                b.set(x, F, z, shell ? Q : ((x + z) & 1) == 0 ? Q : Math.abs(x) < HX ? QC : "minecraft:stone[variant=smooth_andesite]");
                for (int y = F + 1; y < ROOF; y++) {
                    boolean pillar = shell && (Math.abs(x) == W ? (z - Z0) % 4 == 0 : x % 4 == 0);
                    boolean win = shell && !pillar && (Math.abs(x) == W ? (z - Z0) % 4 == 2 : Math.abs(x) % 4 == 2)
                            && (y >= F + 2 && y <= F + 4 || y >= F2 + 2 && y <= F2 + 5);
                    if (shell) {
                        b.set(x, y, z, pillar ? QL : win ? GLASS : y == F2 ? Q : stone(r));
                    } else if (part) {
                        b.set(x, y, z, hallWall && (Math.abs(x) == HX ? (z - HZ) % 6 == 0 : x % 5 == 0) ? QL : BRICK);
                    } else if (y == F2 && !hallCol) {
                        b.set(x, y, z, WOOD);
                    } else {
                        b.clear(x, y, z);
                    }
                }
                // крыша крыльев с зубцами; зал выше
                if (!hallCol) {
                    b.set(x, ROOF, z, shell || Math.abs(x) == HX + 1 ? Q : "minecraft:stone[variant=smooth_andesite]");
                } else {
                    b.clear(x, ROOF, z);
                }
                if (shell && !(Math.abs(x) <= HX && z == Z1)) {
                    b.set(x, ROOF + 1, z, ((x + z) & 1) == 0 ? BRICK : Capital.Q_SLAB);
                }
                if (hallWall) {
                    for (int y = ROOF + 1; y < HALL_ROOF; y++) {
                        boolean win = y >= ROOF + 2 && y <= HALL_ROOF - 2 && (Math.abs(x) == HX ? (z - HZ) % 4 == 2 : Math.abs(x) % 4 == 2);
                        b.set(x, y, z, win ? GLASS : BRICK);
                    }
                } else if (hallCol) {
                    for (int y = ROOF + 1; y < HALL_ROOF; y++) {
                        b.clear(x, y, z);
                    }
                }
                if (hallCol || hallWall) {
                    b.set(x, HALL_ROOF, z, hallWall ? Q : BLUE);
                    if (hallWall) {
                        b.set(x, HALL_ROOF + 1, z, ((x + z) & 1) == 0 ? BRICK : Capital.Q_SLAB);
                    }
                }
            }
        }
        // купол открыт в зал
        int cz = 36, R = 8;
        for (int k = 0; k <= R; k++) {
            double rr = Math.sqrt(R * R - k * k), next = k == R ? 0 : Math.sqrt(R * R - (k + 1) * (k + 1));
            for (int x = -R; x <= R; x++) {
                for (int z = -R; z <= R; z++) {
                    double d = Math.sqrt(x * x + z * z);
                    if (d <= rr + 0.01) {
                        boolean solid = d > next - 1.0 || k == R;
                        b.set(x, HALL_ROOF + k, cz + z, solid ? (k == R ? Capital.GOLD : k == 0 ? QC : BLUE) : AIR);
                    }
                }
            }
        }
        b.set(0, HALL_ROOF + R + 1, cz, Capital.GOLD);
        b.set(0, HALL_ROOF + R + 2, cz, "minecraft:end_rod[facing=up]");
    }

    /** Башня у стены |x| = 20: четыре уровня, лестница в углу, двери на оба этажа и на крышу. */
    static void tower(Blueprint b, int sx, int cz) {
        int cx = sx * 24, rad = 4, top = cz < 30 ? 25 : 31;
        for (int x = cx - rad; x <= cx + rad; x++) {
            for (int z = cz - rad; z <= cz + rad; z++) {
                boolean ex = Math.abs(x - cx) == rad, ez = Math.abs(z - cz) == rad;
                for (int y = 0; y <= top; y++) {
                    if (y < F) {
                        b.set(x, y, z, BRICK);
                    } else if (y == F || y == F2 || y == ROOF || y == top) {
                        b.set(x, y, z, ex || ez ? Q : WOOD);
                    } else if (ex && ez) {
                        b.set(x, y, z, QL);
                    } else if (ex || ez) {
                        boolean win = (ez ? x == cx : z == cz && x != sx * W) && (y == F + 3 || y == F + 4 || y == F2 + 3 || y == F2 + 4 || y >= ROOF + 3 && y <= ROOF + 5 || y >= ROOF + 9 && y <= ROOF + 10);
                        b.set(x, y, z, win ? GLASS : BRICK);
                    } else {
                        b.clear(x, y, z);
                    }
                }
            }
        }
        // шатёр: сплошной
        for (int k = 0; k <= 5; k++) {
            int w = rad + 1 - k;
            for (int x = -w; x <= w; x++) {
                for (int z = -w; z <= w; z++) {
                    b.set(cx + x, top + 1 + k * 2, cz + z, BLUE);
                    b.set(cx + x, top + 2 + k * 2, cz + z, BLUE);
                }
            }
        }
        b.set(cx, top + 13, cz, Capital.GOLD);
        b.set(cx, top + 14, cz, "minecraft:end_rod[facing=up]");
        // лестница у наружной стены
        int lx = cx + sx * (rad - 1), lz = cz + (cz < 30 ? -1 : 1) * 2;
        String f = sx > 0 ? "west" : "east";
        for (int y = F + 1; y <= ROOF; y++) {
            b.set(lx, y, lz, "minecraft:ladder[facing=" + f + "]");
        }
        for (int y : new int[]{F2, ROOF}) {
            b.set(lx, y, lz, "minecraft:trapdoor[facing=" + f + ",half=top,open=false]");
        }
        b.set(lx, F2, lz, "minecraft:ladder[facing=" + f + "]");
        // двери в здание и на крышу
        int dir = sx > 0 ? 3 : 1;
        for (int y : new int[]{F + 1, F2 + 1, ROOF + 1}) {
            b.door(sx * W, y, cz, dir, "dark_oak");
            b.torch(cx + sx * 2, y + 2, cz + (cz < 30 ? 3 : -3), cz < 30 ? 2 : 0);
            b.mark(cx, y, cz, "room");
        }
        b.set(cx + sx * 3, F + 1, cz + (cz < 30 ? 3 : -3), SHELF);
        b.set(cx, F2 + 1, cz + 3, "minecraft:crafting_table");
        if (cz < 30) {
            b.guard(cx, ROOF + 1, cz, "royal_guard");
        }
    }

    /** Парадная лестница и вход под барьером. */
    static void entrance(Blueprint b) {
        b.flight(-4, 1, Z0 - 3, 0, 3, 9, QS, Q);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int z = Z0 - 3; z < Z0; z++) {
                for (int y = 1; y <= F; y++) {
                    b.set(sx * 5, y, z, Q);
                }
            }
            for (int y = F + 1; y <= F + 6; y++) {
                b.set(sx * 5, y, Z0 - 3, QL);
            }
            b.set(sx * 5, F + 1, Z0 - 2, "minecraft:glowstone");
            b.set(sx * 3, F + 6, Z0 - 1, "minecraft:wall_banner[facing=north]");
        }
        for (int x = -5; x <= 5; x++) {
            for (int z = Z0 - 3; z < Z0; z++) {
                b.set(x, F + 7, z, x == -5 || x == 5 || z == Z0 - 3 ? Q : Capital.Q_SLAB);
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int y = F + 1; y <= F + 5; y++) {
                b.set(x, y, Z0, Capital.BARRIER);
                b.mark(x, y, Z0, "barrier");
            }
        }
        // фронтон над входом: сплошной, на всю середину фасада
        for (int k = 0; k <= 8; k++) {
            for (int x = -9 + k; x <= 9 - k; x++) {
                boolean edge = Math.abs(x) == 9 - k || k == 0;
                b.set(x, ROOF + k, Z0, edge ? Q : BRICK);
                b.set(x, ROOF + k, Z0 + 1, edge ? BLUE : BRICK);
            }
        }
        for (int x = -1; x <= 1; x++) {
            for (int y = 3; y <= 5; y++) {
                b.set(x, ROOF + y, Z0, Math.abs(x) + Math.abs(y - 4) <= 1 ? Capital.GOLD : BRICK);
            }
        }
        b.set(-3, F + 6, Z0, QC);
        b.set(3, F + 6, Z0, QC);
        for (int x = -2; x <= 2; x++) {
            b.set(x, F + 6, Z0, QC);
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int y = F + 1; y <= F + 5; y++) {
                b.set(sx * 3, y, Z0, QL);
            }
        }
    }

    /** Приёмная, тронный зал, трон, ниша Разлома за ширмой. */
    static void hall(Blueprint b) {
        // приёмная: дорожка, скамьи, свет; арка в зал
        for (int z = Z0 + 1; z <= 38; z++) {
            for (int x = -1; x <= 1; x++) {
                b.set(x, F + 1, z, "minecraft:carpet[color=red]");
            }
        }
        for (int x = -3; x <= 3; x++) {
            for (int y = F + 1; y <= F + 5; y++) {
                if (Math.abs(x) <= 2) {
                    b.set(x, y, HZ, y == F + 1 && Math.abs(x) <= 1 ? "minecraft:carpet[color=red]" : AIR);
                } else {
                    b.set(x, y, HZ, QL);
                }
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int z = 18; z <= 22; z += 2) {
                b.set(sx * 8, F + 1, z, QS + "[facing=" + (sx > 0 ? "east" : "west") + "]");
            }
            b.torch(sx * 5, F + 4, HZ - 1, 2);
            b.torch(sx * 5, F + 4, Z0 + 1, 0);
            // дверь из приёмной в столовую и библиотеку
            b.door(sx * HX, F + 1, 20, sx > 0 ? 3 : 1, "dark_oak");
            // колонны зала до самого верха, на них светильники
            for (int z = 27; z <= 42; z += 5) {
                for (int y = F + 1; y < HALL_ROOF; y++) {
                    b.set(sx * 7, y, z, QL);
                }
                b.set(sx * 7, F + 5, z - 1, "minecraft:glowstone");
                b.set(sx * 7, F + 12, z - 1, "minecraft:glowstone");
                b.set(sx * 6, F + 7, z, "minecraft:wall_banner[facing=" + (sx > 0 ? "west" : "east") + "]");
            }
            // двери из зала в крылья
            b.door(sx * HX, F + 1, 29, sx > 0 ? 3 : 1, "dark_oak");
            b.door(sx * HX, F + 1, 37, sx > 0 ? 3 : 1, "dark_oak");
            b.door(sx * HX, F + 1, 45, sx > 0 ? 3 : 1, "dark_oak");
            b.guard(sx * 4, F + 1, 20, "royal_guard");
            b.guard(sx * 4, F + 1, 28, "order_captain");
        }
        // галерея второго этажа над приёмной: арки с перилами в зал
        for (int x = -8; x <= 8; x++) {
            if (x % 5 != 0) {
                b.set(x, F2 + 1, HZ, FENCE);
                for (int y = F2 + 2; y <= F2 + 4; y++) {
                    b.clear(x, y, HZ);
                }
            }
        }
        // тронное возвышение: ступень вокруг, золото, трон лицом ко входу
        for (int x = -4; x <= 4; x++) {
            b.set(x, F + 1, 39, QS + "[facing=south]");
            for (int z = 40; z <= 43; z++) {
                b.set(x, F + 1, z, Math.abs(x) == 4 || z == 43 ? Q : Capital.GOLD);
            }
        }
        b.set(0, F + 2, 42, QS + "[facing=south]");
        for (int sx = -1; sx <= 1; sx += 2) {
            b.set(sx, F + 2, 42, QL);
            b.set(sx * 3, F + 2, 42, Capital.GOLD);
            b.set(sx * 3, F + 3, 42, "minecraft:glowstone");
        }
        for (int y = F + 2; y <= F + 5; y++) {
            b.set(0, y, 43, y == F + 5 ? Capital.GOLD : QL);
        }
        // ширма за троном; за ней ниша, где откроется Разлом. Обход с двух сторон
        for (int x = -5; x <= 5; x++) {
            for (int y = F + 1; y <= F + 9; y++) {
                b.set(x, y, 44, Math.abs(x) == 5 ? QL : y == F + 9 ? Q : y >= F + 6 && Math.abs(x) <= 2 ? GLASS : BRICK);
            }
        }
        b.set(-2, F + 7, 43, "minecraft:wall_banner[facing=north]");
        b.set(2, F + 7, 43, "minecraft:wall_banner[facing=north]");
        b.mark(0, F + 1, 34, "king");
        b.mark(0, F + 1, 47, "rift");
        b.torch(-4, F + 4, 49, 2);
        b.torch(4, F + 4, 49, 2);
        b.mark(0, F + 1, 30, "room");
    }

    /** Лестничные: в обоих крыльях марши наверх, в восточном ещё и вниз. */
    static void stairs(Blueprint b) {
        // запад: шесть ступеней от зала к наружной стене
        b.flight(-12, F + 1, 48, 1, 6, 2, SB, BRICK);
        b.flight(12, F + 1, 48, 3, 6, 2, SB, BRICK);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int x = 12; x <= 16; x++) {
                b.set(sx * x, F2 + 1, 47, FENCE);
            }
            b.torch(sx * 11, F + 4, 43, sx > 0 ? 3 : 1);
            b.torch(sx * 11, F2 + 4, 44, sx > 0 ? 3 : 1);
            b.mark(sx * 14, F + 1, 46, "room");
            b.mark(sx * 13, F2 + 1, 45, "room");
        }
    }

    static void rug(Blueprint b, int x0, int y, int z0, int x1, int z1, String c) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int z = z0; z <= z1; z++) {
                if (AIR.equals(b.get(x, y, z))) {
                    b.set(x, y, z, "minecraft:carpet[color=" + c + "]");
                }
            }
        }
    }

    /** Первый этаж: столовая и кухня на западе, библиотека и оружейная на востоке. */
    static void ground(Blueprint b) {
        int y = F + 1;
        // столовая z 17..32
        for (int z = 22; z <= 30; z++) {
            for (int x = -16; x <= -15; x++) {
                b.set(x, y, z, DO + "[facing=" + (x == -16 ? "west" : "east") + ",half=top]");
            }
            if (z % 2 == 0) {
                b.set(-18, y, z, DO + "[facing=west]");
                b.set(-13, y, z, DO + "[facing=east]");
            }
        }
        for (int z = 24; z <= 30; z += 3) {
            b.torch(-11, y + 3, z, 1);
        }
        b.torch(-15, y + 3, 32, 2);
        b.mark(-12, y, 26, "room");
        b.guard(-12, y, 24, "royal_guard");
        b.mark(-12, y, 28, "citizen");
        // кухня z 34..40, дверь из столовой
        b.door(-14, y, 33, 0, "dark_oak");
        for (int x = -18; x <= -16; x++) {
            b.set(x, y, 40, "minecraft:furnace[facing=north]");
        }
        b.set(-19, y, 40, "minecraft:cauldron[level=3]");
        b.set(-19, y, 34, "minecraft:hay_block");
        b.set(-19, y, 35, "minecraft:melon_block");
        b.set(-13, y, 40, "minecraft:crafting_table");
        b.chest(-12, y, 40, 2, "capital_kitchen");
        b.torch(-15, y + 3, 40, 2);
        b.mark(-14, y, 37, "room");
        b.mark(-15, y, 38, "citizen");
        // библиотека
        for (int z = 23; z <= 31; z += 4) {
            for (int x = 13; x <= 17; x++) {
                for (int k = 0; k < 3; k++) {
                    b.set(x, y + k, z, SHELF);
                }
            }
        }
        b.set(18, y, 17, SHELF);
        b.set(17, y, 17, SHELF);
        b.set(12, y, 17, "minecraft:enchanting_table");
        b.set(13, y, 25, DO + "[facing=west]");
        CapitalHouses.table(b, 14, y, 25);
        b.chest(19, y, 32, 1, "capital_library");
        for (int z = 25; z <= 29; z += 4) {
            b.torch(11, y + 3, z, 3);
        }
        b.torch(15, y + 3, 32, 2);
        b.mark(12, y, 21, "room");
        b.mark(15, y, 21, "citizen");
        // оружейная, дверь из библиотеки
        b.door(18, y, 33, 0, "dark_oak");
        b.set(15, y, 40, "minecraft:anvil[facing=east]");
        b.set(17, y, 40, "minecraft:iron_block");
        b.set(18, y, 40, "minecraft:iron_block");
        b.chest(12, y, 40, 2, "capital_armory");
        b.chest(19, y, 38, 1, "capital_armory");
        b.set(12, y, 34, "minecraft:crafting_table");
        b.torch(14, y + 3, 40, 2);
        b.guard(15, y, 37, "royal_guard");
        b.mark(14, y, 37, "room");
    }

    /** Второй этаж: покои Короля и кабинет, зал совета и комната Элис, галерея над приёмной. */
    static void upper(Blueprint b) {
        int y = F2 + 1;
        for (int sx = -1; sx <= 1; sx += 2) {
            b.door(sx * 14, y, 41, 0, "dark_oak");
            b.door(sx * 14, y, 33, 0, "dark_oak");
            b.door(sx * HX, y, 20, sx > 0 ? 3 : 1, "dark_oak");
            for (int z = 20; z <= 30; z += 5) {
                b.torch(sx * 11, y + 3, z == 20 ? 22 : z, sx > 0 ? 3 : 1);
            }
            b.torch(sx * 11, y + 3, 37, sx > 0 ? 3 : 1);
            b.torch(sx * 8, y + 3, Z0 + 1, 0);
        }
        // покои Короля
        b.bed(-17, y, 26, 1);
        b.bed(-17, y, 27, 1);
        for (int k = 0; k < 3; k++) {
            b.set(-19, y + k, 24, FENCE);
            b.set(-19, y + k, 29, FENCE);
        }
        for (int z = 24; z <= 29; z++) {
            b.set(-19, y + 3, z, "minecraft:wool[color=red]");
            b.set(-18, y + 3, z, "minecraft:wool[color=red]");
        }
        rug(b, -16, y, 24, -13, 29, "red");
        b.chest(-19, y, 31, 3, "capital_treasury");
        b.set(-19, y, 32, SHELF);
        b.set(-18, y, 17, SHELF);
        b.set(-17, y, 17, SHELF);
        CapitalHouses.table(b, -13, y, 18);
        b.mark(-14, y, 22, "room");
        // кабинет
        for (int x = -18; x <= -16; x++) {
            b.set(x, y, 37, DO + "[facing=south,half=top]");
        }
        b.set(-17, y, 38, DO + "[facing=south]");
        for (int x = -19; x <= -16; x++) {
            b.set(x, y, 40, SHELF);
            b.set(x, y + 1, 40, SHELF);
        }
        b.mark(-14, y, 37, "room");
        // зал совета: длинный стол
        for (int z = 21; z <= 29; z++) {
            for (int x = 14; x <= 16; x++) {
                b.set(x, y, z, x == 15 ? WOOD : DO + "[facing=" + (x == 14 ? "east" : "west") + ",half=top]");
            }
            if (z % 2 == 0) {
                b.set(12, y, z, DO + "[facing=west]");
                b.set(18, y, z, DO + "[facing=east]");
            }
        }
        b.guard(12, y, 31, "royal_guard");
        b.mark(12, y, 19, "room");
        // комната Элис
        b.bed(18, y, 35, 3);
        b.set(19, y, 34, SHELF);
        b.chest(19, y, 40, 1, "capital_house");
        rug(b, 14, y, 36, 17, 38, "yellow");
        b.set(12, y, 40, "minecraft:anvil[facing=east]");
        b.mark(14, y, 37, "room");
        // галерея
        rug(b, -8, y, 19, 8, 21, "blue");
        b.guard(0, y, 22, "royal_guard");
        b.mark(0, y, 18, "room");
    }

    /** Темница и сокровищница под замком. Пол y = -4, потолок y = 0. */
    static void dungeon(Blueprint b, Random r) {
        // кладка вокруг: сначала сплошной массив, потом выбираем комнаты
        for (int x = -18; x <= 20; x++) {
            for (int z = 38; z <= 49; z++) {
                for (int y = -5; y <= -1; y++) {
                    b.set(x, y, z, stone(r));
                }
            }
        }
        // марш вниз: семь ступеней к наружной стене, проём в полу лестничной
        for (int i = 0; i < 7; i++) {
            for (int z = 43; z <= 44; z++) {
                int x = 12 + i, y = F - i;
                b.set(x, y, z, SB + "[facing=west]");
                for (int k = 1; k <= 4; k++) {
                    if (y + k <= F + 1) {
                        b.clear(x, y + k, z);
                    }
                }
            }
        }
        for (int x = 12; x <= 18; x++) {
            b.set(x, F + 1, 45, FENCE);
        }
        for (int y = -3; y <= -1; y++) {
            for (int z = 43; z <= 44; z++) {
                b.clear(19, y, z);
            }
        }
        // у последней ступени свод ниже, коридор уходит под маршем на запад по z = 46..47
        for (int y = -3; y <= -1; y++) {
            for (int z = 45; z <= 47; z++) {
                b.clear(19, y, z);
            }
            for (int x = -7; x <= 19; x++) {
                b.clear(x, y, 46);
                b.clear(x, y, 47);
            }
        }
        for (int x = -5; x <= 17; x += 6) {
            b.torch(x, -2, 47, 2);
        }
        // четыре камеры к северу от коридора... по z = 40..44, решётка на z = 45
        for (int i = 0; i < 4; i++) {
            int x0 = -6 + i * 4;
            for (int x = x0; x < x0 + 3; x++) {
                for (int y = -3; y <= -1; y++) {
                    for (int z = 41; z <= 44; z++) {
                        b.clear(x, y, z);
                    }
                    b.set(x, y, 45, "minecraft:iron_bars");
                }
            }
            b.door(x0 + 1, -3, 45, 2, "dark_oak");
            b.set(x0, -3, 41, "minecraft:hay_block");
            b.torch(x0 + 1, -2, 41, 0);
        }
        b.guard(12, -3, 46, "royal_guard");
        b.mark(8, -3, 46, "room");
        b.mark(3, -3, 43, "citizen");
        // сокровищница
        for (int x = -16; x <= -9; x++) {
            for (int z = 40; z <= 47; z++) {
                for (int y = -3; y <= -1; y++) {
                    b.clear(x, y, z);
                }
                b.set(x, -4, z, ((x + z) & 1) == 0 ? Q : "minecraft:stone[variant=smooth_andesite]");
            }
        }
        b.door(-8, -3, 46, 1, "dark_oak");
        b.set(-8, -3, 47, BRICK);
        b.set(-8, -2, 47, BRICK);
        b.chest(-16, -3, 42, 3, "capital_treasury");
        b.chest(-16, -3, 45, 3, "capital_treasury");
        b.set(-15, -3, 40, Capital.GOLD);
        b.set(-14, -3, 40, Capital.GOLD);
        b.set(-14, -2, 40, "minecraft:glowstone");
        b.set(-11, -3, 40, Capital.GOLD);
        b.torch(-12, -2, 47, 2);
        b.guard(-12, -3, 44, "royal_guard");
        b.mark(-12, -3, 45, "room");
    }

    private CapitalCastle() {
    }
}
