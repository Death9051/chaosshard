package ru.death.chaosshard.client.magic;

import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import ru.death.chaosshard.client.book.BookArt;
import ru.death.chaosshard.init.ModBlocks;
import ru.death.chaosshard.init.ModItems;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Вкладка «Плоть» Гримуара: живая сеть Ядра и всё, что в ней растёт. Слева оглавление (первой строкой «Плоть и сеть»),
 * справа запись: что это и как работает, и чем добыть (рецепт верстака берётся из игры, у Искроруна — свой способ).
 */
final class FleshPage {

    static final String[] ENTRIES = {"core", "root", "sprout", "cocoon", "beetle", "tree", "stomach", "bud", "sheep"};

    private FleshPage() {
    }

    static ItemStack icon(String id) {
        switch (id) {
            case "core": return new ItemStack(ModBlocks.LAIR);
            case "root": return new ItemStack(ModBlocks.CORE_ROOT);
            case "sprout": return new ItemStack(ModBlocks.CORE_SPROUT);
            case "cocoon": return new ItemStack(ModBlocks.CORE_COCOON);
            case "beetle": return new ItemStack(ModBlocks.CARRIER_BEETLE);
            case "tree": return new ItemStack(ModBlocks.ZHILODREV);
            case "stomach": return new ItemStack(ModBlocks.STOMACH);
            case "bud": return new ItemStack(ModBlocks.HEAL_BUD);
            default: {
                ItemStack egg = new ItemStack(Items.SPAWN_EGG);
                ItemMonsterPlacer.applyEntityIdToItemStack(egg, new ResourceLocation("chaosshard", "spark_sheep"));
                return egg;
            }
        }
    }

    static String name(String id) {
        return "sheep".equals(id) ? I18n.format("entity.chaosshard.spark_sheep.name") : icon(id).getDisplayName();
    }

    @SuppressWarnings("unchecked")
    static void draw(GuiGrimoireMagic g, int sel, int mx, int my) {
        if (sel >= ENTRIES.length) {
            sel = -1;
        }
        g.row(0, new ItemStack(ModBlocks.CORE_ROOT), I18n.format("chaosshard.flesh.net"), BookArt.ACCENT, sel < 0, mx, my);
        for (int i = 0; i < ENTRIES.length; i++) {
            g.row(i + 1, icon(ENTRIES[i]), name(ENTRIES[i]), BookArt.INK, i == sel, mx, my);
        }
        int x = g.pageX(), pw = g.pageW();
        int bottom = g.top() + BookArt.PB - 20;
        String id = sel < 0 ? "net" : ENTRIES[sel];
        int y = g.pageHeading(sel < 0 ? I18n.format("chaosshard.flesh.net") : name(id), g.top() + 19, BookArt.INK);
        y = g.paragraph(I18n.format("chaosshard.flesh." + id + ".desc"), x, y, pw, BookArt.INK) + 6;
        if (sel >= 0) {
            y = g.sectionLine(I18n.format("chaosshard.flesh.obtain"), x, y);
            List<String>[] hover = new List[1];
            if ("sheep".equals(id)) {
                y = stackRow(g, new ItemStack(ModItems.CHAOS_ESSENCE, 2), x, y, pw, mx, my, hover);
                y = g.paragraph(I18n.format("chaosshard.flesh.sheep.obtain"), x, y + 2, pw, BookArt.SOFT);
            } else {
                IRecipe r = recipe(icon(id));
                if (r == null) {
                    y = g.paragraph(I18n.format("chaosshard.flesh.no_recipe"), x, y, pw, BookArt.SOFT);
                } else {
                    for (ItemStack s : ingredients(r)) {
                        y = stackRow(g, s, x, y, pw, mx, my, hover);
                    }
                    int out = r.getRecipeOutput().getCount();
                    if (out > 1) {
                        g.text(I18n.format("chaosshard.flesh.yield", out), x, y + 2, BookArt.GOOD);
                        y += 13;
                    }
                }
            }
            if (hover[0] != null) {
                g.setHover(hover[0]);
            }
        }
        g.noteKey("chaosshard.note.flesh." + id, x + 4, y + 3, bottom, -2.5F);
    }

    private static int stackRow(GuiGrimoireMagic g, ItemStack s, int x, int y, int pw, int mx, int my, List<String>[] hover) {
        RenderHelper.enableGUIStandardItemLighting();
        g.items().renderItemAndEffectIntoGUI(s, x, y);
        RenderHelper.disableStandardItemLighting();
        String name = g.font().trimStringToWidth(s.getCount() + "× " + s.getDisplayName(), pw - 24);
        g.text(name, x + 20, y + 4, BookArt.INK);
        net.minecraft.client.gui.Gui.drawRect(x + 20, y + 16, x + pw, y + 17, 0x407A6894);
        if (mx >= x && mx < x + pw && my >= y && my < y + 17) {
            hover[0] = s.getTooltip(net.minecraft.client.Minecraft.getMinecraft().player, net.minecraft.client.util.ITooltipFlag.TooltipFlags.NORMAL);
        }
        return y + 19;
    }

    /** Рецепт верстака, который делает этот предмет (null — нет). */
    static IRecipe recipe(ItemStack target) {
        Item it = target.getItem();
        for (IRecipe r : ForgeRegistries.RECIPES) {
            ItemStack o = r.getRecipeOutput();
            if (!o.isEmpty() && o.getItem() == it && o.getMetadata() == target.getMetadata()) {
                return r;
            }
        }
        return null;
    }

    /** Ингредиенты рецепта стопками «предмет × сколько»; у словарных раз в секунду меняется показанный вариант. */
    static List<ItemStack> ingredients(IRecipe r) {
        Map<String, ItemStack> out = new LinkedHashMap<>();
        long tick = System.currentTimeMillis() / 1000;
        for (Ingredient in : r.getIngredients()) {
            ItemStack[] m = in.getMatchingStacks();
            if (m.length == 0) {
                continue;
            }
            ItemStack s = m[(int) (tick % m.length)].copy();
            if (s.getMetadata() == net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE) {
                s.setItemDamage(0);
            }
            // одинаковые ингредиенты (и все варианты одного словаря) складываем в одну строку
            String key = m.length > 1 ? "ore#" + java.util.Arrays.hashCode(java.util.Arrays.stream(m).map(x -> x.getItem().getRegistryName() + ":" + x.getMetadata()).toArray())
                    : s.getItem().getRegistryName() + ":" + s.getMetadata();
            ItemStack was = out.get(key);
            if (was == null) {
                s.setCount(1);
                out.put(key, s);
            } else {
                was.grow(1);
            }
        }
        return new ArrayList<>(out.values());
    }
}
