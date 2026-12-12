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
}
