package ru.death.chaosshard.quest.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementList;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.EnumTypeAdapterFactory;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import ru.death.chaosshard.ChaosShard;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Окно задачи «достижение» в Better Questing берёт значок, название и описание из списка достижений клиента.
 * Сервер шлёт туда только видимые достижения, а наши вехи скрыты до получения, поэтому BQ рисовал знак вопроса и сырой id.
 *
 * Перед окном BQ сюда дописываются недостающие достижения из его задач, прочитанные из файлов модов.
 * Они висят под своим корнем без значка, поэтому в обычном окне достижений их не видно (вкладку там даёт только корень со значком).
 * Когда сервер присылает настоящее достижение, оно просто заменяет нашу копию.
 */
@SideOnly(Side.CLIENT)
public final class QuestAdvancementIcons {

    public static final ResourceLocation HOLDER = new ResourceLocation(ChaosShard.MODID, "bq_icons");

    private static final String IMPOSSIBLE = "{\"x\":{\"trigger\":\"minecraft:impossible\"}}";

    private static final Gson GSON = new GsonBuilder()
            .registerTypeHierarchyAdapter(Advancement.Builder.class, (JsonDeserializer<Advancement.Builder>) (json, type, ctx) ->
                    Advancement.Builder.deserialize(JsonUtils.getJsonObject(json, "advancement"), ctx))
            .registerTypeAdapter(AdvancementRewards.class, new AdvancementRewards.Deserializer())
            .registerTypeHierarchyAdapter(ITextComponent.class, new ITextComponent.Serializer())
            .registerTypeHierarchyAdapter(Style.class, new Style.Serializer())
            .registerTypeAdapterFactory(new EnumTypeAdapterFactory())
            .create();

    private static boolean warned;

    @SubscribeEvent
    public void onGui(GuiOpenEvent e) {
        GuiScreen gui = e.getGui();
        if (gui == null || !gui.getClass().getName().startsWith("betterquesting.") || !Loader.isModLoaded("betterquesting")) {
            return;
        }
        try {
            fill(BqTaskAdvancements.collect());
        } catch (Throwable t) {
            if (!warned) {
                warned = true;
                ChaosShard.LOG.warn("Не удалось дописать достижения для окна квестов", t);
            }
        }
    }

    /** Дописывает в список клиента те достижения из {@code ids}, которых там нет. Возвращает, сколько дописано. */
    public static int fill(Collection<ResourceLocation> ids) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.player.connection == null) {
            return 0;
        }
        AdvancementList list = mc.player.connection.getAdvancementManager().getAdvancementList();
        Map<ResourceLocation, Advancement.Builder> add = new LinkedHashMap<>();
        for (ResourceLocation id : ids) {
            if (!HOLDER.equals(id) && list.getAdvancement(id) == null) {
                Advancement.Builder b = load(id);
                if (b != null) {
                    add.put(id, b);
                }
            }
        }
        if (add.isEmpty()) {
            return 0;
        }
        if (list.getAdvancement(HOLDER) == null) {
            JsonObject root = new JsonObject();
            root.add("criteria", GSON.fromJson(IMPOSSIBLE, JsonObject.class));
            Map<ResourceLocation, Advancement.Builder> holder = new HashMap<>();
            holder.put(HOLDER, GSON.fromJson(root, Advancement.Builder.class));
            list.loadAdvancements(holder);
        }
        int n = add.size();
        list.loadAdvancements(add);   // список забирает записи из переданной карты
        return n;
    }

    /** Достижение из файла мода: только значок, название и описание, под нашим корнем. */
    static Advancement.Builder load(ResourceLocation id) {
        String path = "/assets/" + id.getNamespace() + "/advancements/" + id.getPath() + ".json";
        try (InputStream in = QuestAdvancementIcons.class.getResourceAsStream(path)) {
            if (in == null) {
                return null;
            }
            JsonObject json = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            if (!json.has("display")) {
                return null;
            }
            JsonObject copy = new JsonObject();
            copy.addProperty("parent", HOLDER.toString());
            copy.add("display", json.get("display"));
            copy.add("criteria", GSON.fromJson(IMPOSSIBLE, JsonObject.class));
            return GSON.fromJson(copy, Advancement.Builder.class);
        } catch (Exception ex) {
            return null;
        }
    }
}
