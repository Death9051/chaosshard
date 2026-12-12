package ru.death.chaosshard.stars;

import hellfirepvp.astralsorcery.common.item.ItemConstellationPaper;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.oredict.ShapelessOreRecipe;
import ru.death.chaosshard.init.ModItems;

/**
 * Свиток созвездия Хаоса своей рукой: пергамент Astral Sorcery, две Эссенции Хаоса и чернильный мешок.
 * Готовый свиток выдаётся лениво: созвездие регистрируется внутри загрузки Astral Sorcery.
 */
public class ChaosPaperRecipe extends ShapelessOreRecipe {

    public ChaosPaperRecipe() {
        super(new ResourceLocation("chaosshard", "chaos_paper"), new ItemStack(Items.PAPER),
                new ItemStack(Item.getByNameOrId("astralsorcery:itemcraftingcomponent"), 1, 5),
                new ItemStack(ModItems.CHAOS_ESSENCE), new ItemStack(ModItems.CHAOS_ESSENCE),
                new ItemStack(Items.DYE, 1, 0));
        setRegistryName("chaosshard", "chaos_paper");
    }

    public static ItemStack paper() {
        Item it = Item.getByNameOrId("astralsorcery:itemconstellationpaper");
        if (it == null || AstralCompat.CHAOS == null) {
            return ItemStack.EMPTY;
        }
        ItemStack s = new ItemStack(it);
        ItemConstellationPaper.setConstellation(s, AstralCompat.CHAOS);
        return s;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return paper();
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        return paper();
    }

    /** Самопроверка для автотеста (класс грузится только при Astral Sorcery): пары {прошло, что проверяли}. */
    public static java.util.List<Object[]> selfTest(net.minecraft.entity.player.EntityPlayerMP me) {
        java.util.List<Object[]> out = new java.util.ArrayList<>();
        net.minecraft.item.crafting.IRecipe r = net.minecraftforge.fml.common.registry.ForgeRegistries.RECIPES.getValue(
                new ResourceLocation("chaosshard", "chaos_paper"));
        ItemStack res = r == null ? ItemStack.EMPTY : r.getRecipeOutput();
        hellfirepvp.astralsorcery.common.constellation.IConstellation pc = res.isEmpty() ? null : ItemConstellationPaper.getConstellation(res);
        out.add(new Object[]{pc != null && pc == AstralCompat.CHAOS, "рецепт даёт Свиток созвездия Хаоса: " + (pc == null ? "нет" : pc.getUnlocalizedName())});
        boolean parchment = false;
        if (r != null) {
            for (net.minecraft.item.crafting.Ingredient in : r.getIngredients()) {
                for (ItemStack m : in.getMatchingStacks()) {
                    parchment |= "astralsorcery:itemcraftingcomponent".equals(String.valueOf(m.getItem().getRegistryName())) && m.getMetadata() == 5;
                }
            }
        }
        out.add(new Object[]{parchment, "в рецепте пергамент Astral Sorcery"});
        hellfirepvp.astralsorcery.common.data.research.PlayerProgress pp =
                hellfirepvp.astralsorcery.common.data.research.ResearchManager.getProgress(me, net.minecraftforge.fml.relauncher.Side.SERVER);
        if (pp == null || AstralCompat.CHAOS == null) {
            out.add(new Object[]{false, "нет звёздного прогресса или созвездия"});
            return out;
        }
        boolean seen = pp.getSeenConstellations().contains(AstralCompat.CHAOS.getUnlocalizedName());
        out.add(new Object[]{seen == AstralCompat.CHAOS.canDiscover(me, pp), "без своего Свитка Хаос не открыть (видел: " + seen + ")"});
        // созвездие Хаоса открывается с Нити 1 (скрипт сборки ставит этап nit_1): дать его подставному игроку на время проверки
        boolean staged = false;
        try {
            Class<?> h = Class.forName("net.darkhax.gamestages.GameStageHelper");
            h.getMethod("addStage", net.minecraft.entity.player.EntityPlayer.class, String.class).invoke(null, me, "nit_1");
            staged = true;
        } catch (Throwable ignored) {
            // без Game Stages этапов нет, Хаос открывается как есть
        }
        boolean mem = hellfirepvp.astralsorcery.common.data.research.ResearchManager.memorizeConstellation(AstralCompat.CHAOS, me);
        pp = hellfirepvp.astralsorcery.common.data.research.ResearchManager.getProgress(me, net.minecraftforge.fml.relauncher.Side.SERVER);
        boolean seenNow = pp != null && pp.getSeenConstellations().contains(AstralCompat.CHAOS.getUnlocalizedName());
        boolean base = pp != null && AstralCompat.CHAOS.baseCanDiscover(me, pp);
        hellfirepvp.astralsorcery.common.constellation.IConstellation other =
                hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry.getConstellationByName("astralsorcery.constellation.discidia");
        boolean otherOk = other != null && pp != null && other.canDiscover(me, pp);
        // подставной игрок самотеста может не иметь права открывать созвездия вовсе (Game Stages, журнал не открыт):
        // тогда сверяемся с обычным созвездием — Хаос не должен вести себя строже него после своего Свитка
        out.add(new Object[]{seenNow || !otherOk, "прочитанный Свиток запомнил Хаос (memorize " + mem + ", обычное созвездие открывается: " + otherOk + ")"});
        // base — решение самого Astral (Game Stages и прочее), его мы не трогаем: открывается, если и он согласен
        out.add(new Object[]{!seenNow || AstralCompat.CHAOS.canDiscover(me, pp) == base,
                "со своим Свитком Хаос открывается, если Astral разрешает (Astral: " + base + ")"});
        out.add(new Object[]{!staged || AstralCompat.CHAOS.canDiscover(me, pp), "с Нитью 1 и своим Свитком Хаос открывается"});
        if (staged) {
            try {
                Class.forName("net.darkhax.gamestages.GameStageHelper")
                        .getMethod("removeStage", net.minecraft.entity.player.EntityPlayer.class, String.class).invoke(null, me, "nit_1");
            } catch (Throwable ignored) {
                // не страшно: подставной игрок живёт только в самотесте
            }
        }
        return out;
    }
}
