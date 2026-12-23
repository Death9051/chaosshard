package ru.death.chaosshard.structure;

import com.google.common.base.Optional;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityLockableLoot;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import ru.death.chaosshard.ChaosShard;
import ru.death.chaosshard.structure.bp.Blueprint;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** Ставит {@link Blueprint} в мир: разбор строк блоков, поворот, опоры, сундуки с добычей. */
public final class BlueprintPlacer {

    private static final Map<String, IBlockState> CACHE = new HashMap<>();
    /** Строки блоков, которые не удалось разобрать (для автотеста). */
    public static final Set<String> FAILED = new LinkedHashSet<>();

    public static IBlockState parse(String id) {
        IBlockState cached = CACHE.get(id);
        if (cached != null) {
            return cached;
        }
        IBlockState st = doParse(id);
        CACHE.put(id, st);
        return st;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static IBlockState doParse(String id) {
        String name = id;
        String props = null;
        int br = id.indexOf('[');
        if (br > 0) {
            name = id.substring(0, br);
            props = id.substring(br + 1, id.length() - 1);
        }
        Block block = Block.REGISTRY.getObject(new ResourceLocation(name));
        if (block == Blocks.AIR && !name.equals("minecraft:air")) {
            fail(id, "нет блока");
            return Blocks.STONE.getDefaultState();
        }
        IBlockState st = block.getDefaultState();
        if (props != null) {
            for (String kv : props.split(",")) {
                String[] p = kv.split("=");
                IProperty prop = block.getBlockState().getProperty(p[0]);
                if (prop == null) {
                    fail(id, "нет свойства " + p[0]);
                    continue;
                }
                Optional v = prop.parseValue(p[1]);
                if (!v.isPresent()) {
                    fail(id, "нет значения " + p[1]);
                    continue;
                }
                st = st.withProperty(prop, (Comparable) v.get());
            }
        }
        return st;
    }

    private static void fail(String id, String why) {
        if (FAILED.add(id)) {
            ChaosShard.LOG.warn("Чертёж: не разобрал «{}» — {}", id, why);
        }
    }

    public static Rotation rotation(int rot) {
        return Rotation.values()[rot & 3];
    }

    /** Относительная точка → мировая с поворотом на rot×90° по часовой. */
    public static BlockPos at(BlockPos origin, int x, int y, int z, int rot) {
        int rx = x, rz = z;
        for (int i = 0; i < (rot & 3); i++) {
            int t = rx;
            rx = -rz;
            rz = t;
        }
        return origin.add(rx, y, rz);
    }

    /**
     * Поставить чертёж целиком. origin — центр на уровне земли (первый воздушный слой).
     * Сначала расчищает объём (деревья, трава), потом блоки, опоры до грунта, сундуки.
     */
    public static void place(World world, Blueprint b, BlockPos origin, int rot, Random rand) {
        Job j = new Job(world, b, origin, rot, rand);
        while (!j.run(Long.MAX_VALUE)) {
            // за один вызов до конца
        }
    }

    /** Постройка, которую можно вести порциями: столица за один тик подвесила бы игру. */
    public static final class Job {
        final World world;
        final Blueprint b;
        final BlockPos origin;
        final int rot, top;
        final Random rand;
        final Rotation rotation;
        final java.util.List<Long> columns, air = new java.util.ArrayList<>();
        final java.util.List<Map.Entry<Long, String>> solid = new java.util.ArrayList<>(), footings;
        int stage, i;

        public Job(World world, Blueprint b, BlockPos origin, int rot, Random rand) {
            this.world = world;
            this.b = b;
            this.origin = origin;
            this.rot = rot;
            this.rand = rand;
            rotation = rotation(rot);
            top = Math.max(b.bounds()[4] + 2, b.clearTo);
            java.util.Set<Long> cols = new java.util.LinkedHashSet<>();
            for (Map.Entry<Long, String> e : b.blocks.entrySet()) {
                long k = e.getKey();
                cols.add(Blueprint.key(Blueprint.kx(k), 0, Blueprint.kz(k)));
                if (Blueprint.AIR.equals(e.getValue())) {
                    air.add(k);
                } else {
                    solid.add(e);
                }
            }
            columns = new java.util.ArrayList<>(cols);
            // снизу вверх (цветы уже на готовую опору); то, что держится за соседа (факелы, лестницы, знамёна), после всех стен
            solid.sort(java.util.Comparator.<Map.Entry<Long, String>>comparingInt(e -> hangs(e.getValue()) ? 1 : 0)
                    .thenComparingInt(e -> Blueprint.ky(e.getKey())));
            footings = new java.util.ArrayList<>(b.footings.entrySet());
        }

        /** Работать не дольше nanos; true, когда всё готово. */
        public boolean run(long nanos) {
            long start = System.nanoTime();
            int n = 0;
            while (stage < 5) {
                int size = stage == 0 ? columns.size() : stage == 1 ? air.size() : stage == 2 ? solid.size() : stage == 3 ? footings.size() : b.chests.size();
                if (i >= size) {
                    stage++;
                    i = 0;
                    continue;
                }
                step(i++);
                if ((++n & 15) == 0 && System.nanoTime() - start > nanos) {
                    return false;
                }
            }
            return true;
        }

        private BlockPos pos(long k) {
            return at(origin, Blueprint.kx(k), Blueprint.ky(k), Blueprint.kz(k), rot);
        }

        private void step(int n) {
            switch (stage) {
                case 0: clear(columns.get(n)); break;
                // сначала воздух, чтобы тропа не легла под грунт и не стала землёй
                case 1: world.setBlockState(pos(air.get(n)), Blocks.AIR.getDefaultState(), 2); break;
                case 2: put(solid.get(n)); break;
                case 3: foot(footings.get(n)); break;
                default: chest(b.chests.get(n));
            }
        }

        /** Расчистка: всё, что выше земли в пятне постройки, долой (листва, брёвна, трава; под городом и холмы). */
        private void clear(long k) {
            int x = Blueprint.kx(k), z = Blueprint.kz(k);
            int sky = world.getHeight(at(origin, x, 0, z, rot)).getY() - origin.getY() + 1;   // выше пусто, смотреть незачем
            for (int y = Math.min(sky, top); y >= 0; y--) {
                BlockPos p = at(origin, x, y, z, rot);
                IBlockState s = world.getBlockState(p);
                if (!s.getBlock().isAir(s, world, p) && !b.blocks.containsKey(Blueprint.key(x, y, z))) {
                    Material m = s.getMaterial();
                    if (m == Material.LEAVES || m == Material.WOOD || m == Material.PLANTS || m == Material.VINE
                            || m == Material.SNOW || m.isReplaceable() || y <= Math.max(2, b.clearTo)) {
                        world.setBlockState(p, Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
        }

        private void put(Map.Entry<Long, String> e) {
            BlockPos p = pos(e.getKey());
            IBlockState st = parse(e.getValue()).withRotation(rotation);
            world.setBlockState(p, st, 2);
            if (b.banner != null && st.getBlock() instanceof net.minecraft.block.BlockBanner) {
                TileEntity te = world.getTileEntity(p);
                if (te instanceof net.minecraft.tileentity.TileEntityBanner) {
                    ((net.minecraft.tileentity.TileEntityBanner) te).setItemValues(net.minecraft.item.ItemBanner.makeBanner(
                            net.minecraft.item.EnumDyeColor.valueOf(b.banner), null), false);
                }
            }
        }

        /** Опора: от нижнего слоя вниз до твёрдого грунта (не глубже 24). */
        private void foot(Map.Entry<Long, String> e) {
            IBlockState st = parse(e.getValue());
            BlockPos p = pos(e.getKey()).down();
            for (int d = 0; d < 24 && p.getY() > 1; d++, p = p.down()) {
                IBlockState s = world.getBlockState(p);
                if (s.isOpaqueCube() && s.getMaterial() != Material.LEAVES && s.getMaterial() != Material.WOOD) {
                    break;
                }
                world.setBlockState(p, st, 2);
            }
        }

        private void chest(Blueprint.Mark c) {
            TileEntity te = world.getTileEntity(at(origin, c.x, c.y, c.z, rot));
            if (te instanceof TileEntityLockableLoot) {
                ((TileEntityLockableLoot) te).setLootTable(new ResourceLocation(ru.death.chaosshard.Tags.MOD_ID, "structures/" + c.kind), rand.nextLong());
            }
        }
    }

    private static boolean hangs(String id) {
        return id.startsWith("minecraft:torch") || id.startsWith("minecraft:ladder") || id.contains("banner")
                || id.contains("trapdoor") || id.contains("vine");
    }

    private BlueprintPlacer() {
    }
}
