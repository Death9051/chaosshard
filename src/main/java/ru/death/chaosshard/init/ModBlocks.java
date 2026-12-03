package ru.death.chaosshard.init;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import ru.death.chaosshard.Tags;

import java.util.ArrayList;
import java.util.List;

/**
 * Блоки мода.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class ModBlocks {

    /** Хаосит — застывшая материя Плана Хаоса, из него сложен остров Преддверия. */
    public static Block CHAOS_STONE;
    /** Корка Преддверия — верхний слой острова, в ней мерцает звёздная пыль. */
    public static Block CHAOS_CRUST;

    public static Block BREACH_ALTAR;
    /** Осквернённая пашня: мотыга по скверной земле, воды не нужно. */
    public static Block DEFILED_FARMLAND;
    /** Сеть Живого Ядра: Корень (приём), Отросток (отдача), Кокон (запас). */
    public static Block CORE_ROOT, CORE_SPROUT, CORE_COCOON;
    /** Жилодрев: Росток/Сердцевина, ствол и листва (у ствола и листвы нет предмета). */
    public static Block ZHILODREV, ZHILODREV_LOG, ZHILODREV_LEAVES;
    /** Желудок (переваривает органику в жижу, подкармливает рост) и Целебный бутон (лечит своих). */
    public static Block STOMACH, HEAL_BUD;
    /** Кровосток: расширение Якоря Жатвы, сливает кровь мобов поля в пьедесталы. */
    public static Block BLOOD_DRAIN;
    /** Жук-переносчик: переносит предметы между инвентарями по каналу. */
    public static Block CARRIER_BEETLE;
    public static Block RITUAL_SPIRE;
    /** Знак мела — без своего предмета (рисуется Мелом Хаоса). */
    public static Block CHALK;
    /** Сегменты выросшего Якоря (без предмета). */
    public static Block ANCHOR_PART;
    public static Block ANCHOR_RIM;
    public static Block TROPHY;
    /** Могила Осколка: встаёт на месте гибели с выпавшими вещами. */
    public static Block GRAVE;
    public static Block RITUAL_BOWL;
    public static Block STAR_PUMP;
    public static Block DEFILED_GENERATOR;
    public static Block CAPITAL_BARRIER, RIFT_GATE, RIFT_PYLON;
    public static Block TRIAL_SEAL, TRIAL_RUNE, TRIAL_EXIT;
    public static Block LAIR;
    public static Block ISLAND_HEART;
    public static Block CHAOS_ANCHOR;
    public static Block HEART_HARVESTER;
    /** Святой камень Ордена и он же после осквернения. */
    public static Block SHRINE_STONE;
    public static Block DESECRATED_STONE;
    /** Печать отступления Вельмора. */
    public static Block VELMOR_SEAL;
    /** Знак покровителя деревни. */
    public static Block PATRON_SIGIL;
    /** Жила Завесы — нарост Сердца с модулем «Богатство». */
    public static Block VEIL_VEIN;
    public static Block ORDER_BEACON;
    public static Block RITUAL_SPHERE;
    /** Клещ Тяги — сфера Тяги, поставленная на хранилище (без своего предмета, ломается в сферу). */
    public static Block PULL_BEETLE;
    /** Стол Хаоса — зачарования без случайности. */
    public static Block CHAOS_ENCHANTER;

    /** Тестовые блоки-структуры (только творческий режим). */
    public static final List<Block> SEEDS = new ArrayList<>();

    /** Застывший Хаос — плиты Тропы Хаоса (рассыпаются сами). */
    public static Block CHAOS_TRAIL;
    public static final List<Block> ALL = new ArrayList<>();

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        CHAOS_STONE = add(new SimpleBlock(Material.GROUND, SoundType.STONE, 1.2F, 12.0F, 0.0F), "chaos_stone");
        CHAOS_CRUST = add(new ru.death.chaosshard.breach.BlockCrust(), "chaos_crust");
        ISLAND_HEART = add(new ru.death.chaosshard.heart.BlockHeart(), "island_heart");
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.heart.TileHeart.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "island_heart"));
        HEART_HARVESTER = add(new ru.death.chaosshard.heart.BlockHarvester(), "heart_harvester");
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.heart.TileHarvester.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "heart_harvester"));
        VEIL_VEIN = add(new ru.death.chaosshard.heart.BlockVeilVein(), "veil_vein");
        SHRINE_STONE = add(new ru.death.chaosshard.order.BlockShrineStone(), "shrine_stone");
        DESECRATED_STONE = add(new SimpleBlock(Material.ROCK, SoundType.STONE, 3.0F, 30.0F, 0.3F), "desecrated_stone");
        VELMOR_SEAL = add(new ru.death.chaosshard.hero.BlockVelmorSeal(), "velmor_seal");
        PATRON_SIGIL = add(new ru.death.chaosshard.village.BlockPatronSigil(), "patron_sigil");
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.village.TilePatronSigil.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "patron_sigil"));
        CHAOS_ANCHOR = add(new ru.death.chaosshard.anchor.BlockAnchor(), "chaos_anchor");
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.anchor.TileAnchor.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "chaos_anchor"));
        BREACH_ALTAR = add(new ru.death.chaosshard.breach.BlockBreachAltar(), "breach_altar");
        DEFILED_FARMLAND = add(new ru.death.chaosshard.anchor.BlockDefiledFarmland(), "defiled_farmland");
        CORE_ROOT = add(new ru.death.chaosshard.core.BlockNetNode(ru.death.chaosshard.core.BlockNetNode.Kind.ROOT), "core_root");
        CORE_SPROUT = add(new ru.death.chaosshard.core.BlockNetNode(ru.death.chaosshard.core.BlockNetNode.Kind.SPROUT), "core_sprout");
        CORE_COCOON = add(new ru.death.chaosshard.core.BlockNetNode(ru.death.chaosshard.core.BlockNetNode.Kind.COCOON), "core_cocoon");
        CARRIER_BEETLE = add(new ru.death.chaosshard.core.BlockCarrierBeetle(), "carrier_beetle");
        ZHILODREV = add(new ru.death.chaosshard.core.BlockZhilodrev(), "zhilodrev");
        STOMACH = add(new ru.death.chaosshard.core.BlockStomach(), "stomach");
        BLOOD_DRAIN = add(new ru.death.chaosshard.anchor.BlockBloodDrain(), "blood_drain");
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.anchor.TileBloodDrain.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "blood_drain"));
        HEAL_BUD = add(new ru.death.chaosshard.core.BlockHealBud(), "heal_bud");
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.core.TileStomach.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "stomach"));
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.core.TileHealBud.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "heal_bud"));
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.core.TileZhilodrev.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "zhilodrev"));
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.core.TileNetRoot.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "core_root"));
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.core.TileNetSprout.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "core_sprout"));
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.core.TileNetCocoon.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "core_cocoon"));
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.core.TileCarrierBeetle.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "carrier_beetle"));
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.breach.TileBreachAltar.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "breach_altar"));
        RITUAL_SPIRE = add(new ru.death.chaosshard.breach.BlockRitualSpire(), "ritual_spire");
        for (ru.death.chaosshard.debug.StructureBuilder.Kind k : ru.death.chaosshard.debug.StructureBuilder.Kind.values()) {
            SEEDS.add(add(new ru.death.chaosshard.debug.BlockStructureSeed(k), "seed_" + k.name().toLowerCase()));
        }
        RITUAL_BOWL = add(new ru.death.chaosshard.ritual.BlockRitualBowl(), "ritual_bowl");
        STAR_PUMP = add(new ru.death.chaosshard.pump.BlockStarPump(), "star_pump");
        DEFILED_GENERATOR = add(new ru.death.chaosshard.tech.BlockDefiledGenerator(), "defiled_generator");
        CAPITAL_BARRIER = add(new ru.death.chaosshard.act5.Act5Blocks.Barrier(), "capital_barrier");
        RIFT_GATE = add(new ru.death.chaosshard.act5.Act5Blocks.Gate(), "rift_gate");
        RIFT_PYLON = add(new ru.death.chaosshard.act5.Act5Blocks.Pylon(), "rift_pylon");
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.tech.TileDefiledGenerator.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "defiled_generator"));
        TRIAL_SEAL = add(new ru.death.chaosshard.trial.TrialBlocks.Seal(), "trial_seal");
        TRIAL_RUNE = add(new ru.death.chaosshard.trial.TrialBlocks.Rune(), "trial_rune");
        TRIAL_EXIT = add(new ru.death.chaosshard.trial.TrialBlocks.Exit(), "trial_exit");
        LAIR = add(new ru.death.chaosshard.lair.BlockLair(), "lair_core");
        ORDER_BEACON = add(new ru.death.chaosshard.structure.BlockOrderBeacon(), "order_beacon");
        CHAOS_ENCHANTER = add(new ru.death.chaosshard.enchant.BlockChaosEnchanter(), "chaos_enchanter");
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.enchant.TileChaosEnchanter.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "chaos_enchanter"));
        CHAOS_TRAIL = add(new ru.death.chaosshard.spell.BlockChaosTrail(), "chaos_trail");
        CHAOS_TRAIL.setCreativeTab(null);
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.structure.TileOrderBeacon.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "order_beacon"));
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.lair.TileLair.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "lair_core"));
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.pump.TileStarPump.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "star_pump"));
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.ritual.TileRitualBowl.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "ritual_bowl"));
        for (Block block : ALL) {
            event.getRegistry().register(block);
        }
        CHALK = new ru.death.chaosshard.ritual.BlockChalk();
        CHALK.setRegistryName(Tags.MOD_ID, "chalk_rune");
        CHALK.setTranslationKey(Tags.MOD_ID + ".chalk_rune");
        event.getRegistry().register(CHALK);
        RITUAL_SPHERE = new ru.death.chaosshard.ritual.BlockRitualSphere();
        RITUAL_SPHERE.setRegistryName(Tags.MOD_ID, "ritual_sphere");
        RITUAL_SPHERE.setTranslationKey(Tags.MOD_ID + ".ritual_sphere");
        event.getRegistry().register(RITUAL_SPHERE);
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.ritual.TileRitualSphere.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "ritual_sphere"));
        ANCHOR_PART = new ru.death.chaosshard.anchor.BlockAnchorPart();
        ANCHOR_PART.setRegistryName(Tags.MOD_ID, "anchor_part");
        ANCHOR_PART.setTranslationKey(Tags.MOD_ID + ".chaos_anchor");
        event.getRegistry().register(ANCHOR_PART);
        ANCHOR_RIM = new ru.death.chaosshard.anchor.BlockAnchorRim();
        ANCHOR_RIM.setRegistryName(Tags.MOD_ID, "anchor_rim");
        ANCHOR_RIM.setTranslationKey(Tags.MOD_ID + ".chaos_anchor");
        event.getRegistry().register(ANCHOR_RIM);
        TROPHY = new ru.death.chaosshard.hero.BlockTrophy();
        TROPHY.setRegistryName(Tags.MOD_ID, "hero_trophy");
        TROPHY.setTranslationKey(Tags.MOD_ID + ".hero_trophy");
        event.getRegistry().register(TROPHY);
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.hero.TileTrophy.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "hero_trophy"));
        PULL_BEETLE = new ru.death.chaosshard.ritual.BlockPullBeetle();
        PULL_BEETLE.setRegistryName(Tags.MOD_ID, "pull_beetle");
        PULL_BEETLE.setTranslationKey(Tags.MOD_ID + ".pull_beetle");
        event.getRegistry().register(PULL_BEETLE);
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.ritual.TilePullBeetle.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "pull_beetle"));
        ZHILODREV_LOG = new ru.death.chaosshard.core.BlockZhilodrevLog();
        ZHILODREV_LOG.setRegistryName(Tags.MOD_ID, "zhilodrev_log");
        ZHILODREV_LOG.setTranslationKey(Tags.MOD_ID + ".zhilodrev_log");
        event.getRegistry().register(ZHILODREV_LOG);
        ZHILODREV_LEAVES = new ru.death.chaosshard.core.BlockZhilodrevLeaves();
        ZHILODREV_LEAVES.setRegistryName(Tags.MOD_ID, "zhilodrev_leaves");
        ZHILODREV_LEAVES.setTranslationKey(Tags.MOD_ID + ".zhilodrev_leaves");
        event.getRegistry().register(ZHILODREV_LEAVES);
        GRAVE = new ru.death.chaosshard.death.BlockGrave();
        GRAVE.setRegistryName(Tags.MOD_ID, "grave");
        GRAVE.setTranslationKey(Tags.MOD_ID + ".grave");
        event.getRegistry().register(GRAVE);
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ru.death.chaosshard.death.TileGrave.class,
                new net.minecraft.util.ResourceLocation(Tags.MOD_ID, "grave"));
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        for (Block block : ALL) {
            Item item = new ItemBlock(block).setRegistryName(block.getRegistryName());
            event.getRegistry().register(item);
        }
    }

    private static Block add(Block block, String name) {
        block.setRegistryName(Tags.MOD_ID, name);
        block.setTranslationKey(Tags.MOD_ID + "." + name);
        block.setCreativeTab(ru.death.chaosshard.ChaosTab.TAB);
        ALL.add(block);
        return block;
    }

    /** Простой блок с настройками в конструкторе (setSoundType в 1.12 защищённый). */
    public static class SimpleBlock extends Block {
        public SimpleBlock(Material material, SoundType sound, float hardness, float resistance, float light) {
            super(material);
            setSoundType(sound);
            setHardness(hardness);
            setResistance(resistance);
            setLightLevel(light);
            // Ломается рукой (материал не требует инструмента), кирка — быстрее
            setHarvestLevel("pickaxe", 0);
        }
    }

    private ModBlocks() {
    }
}
