package ru.death.chaosshard.client;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.resources.I18n;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import ru.death.chaosshard.ChaosShard;
import ru.death.chaosshard.Tags;
import ru.death.chaosshard.init.ModBlocks;
import ru.death.chaosshard.init.ModItems;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Клиентский прогон для CI (-Dchaosshard.clienttest=true): главное меню, плоский творческий мир, все блоки и существа мода
 * перед камерой, окна Гримуара, Сердца, Якоря и вкладка мода в творческом инвентаре — со снимками экрана.
 * Заодно проверяет модели предметов и блоков, отрисовщики существ и названия. Отчёт — chaosshard-clienttest.txt, затем выход.
 */
@SideOnly(Side.CLIENT)
public class ClientTest {

    public static void init() {
        if (Boolean.getBoolean("chaosshard.clienttest")) {
            MinecraftForge.EVENT_BUS.register(new ClientTest());
            ChaosShard.LOG.info("[clienttest] включён");
        }
    }

    private final Minecraft mc = Minecraft.getMinecraft();
    private final List<String> out = new ArrayList<>();
    private int pass, fail;
    private int step, wait, ticks;
    /** Снять экран после ближайшего кадра. */
    private String shot;
    private BlockPos origin, heart, anchor, enchanter;
    private final List<Entity> shown = new ArrayList<>();

    private void line(String s) {
        out.add(s);
        ChaosShard.LOG.info("[clienttest] {}", s);
    }

    private void check(boolean ok, String what) {
        if (ok) {
            pass++;
        } else {
            fail++;
        }
        line((ok ? "  [OK]   " : "  [FAIL] ") + what);
    }

    @SubscribeEvent
    public void onRender(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.END || shot == null) {
            return;
        }
        try {
            ScreenShotHelper.saveScreenshot(mc.gameDir, "ct_" + shot + ".png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
            line("  снимок: ct_" + shot + ".png");
        } catch (Throwable t) {
            line("  снимок не снят: " + t);
        }
        shot = null;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        ticks++;
        if (ticks > 20 * 60 * 8) {
            line("время вышло на шаге " + step);
            finish();
            return;
        }
        if (shot != null) {
            return;   // кадры в виртуальном экране редкие: ждём, пока снимок снят, и только потом меняем экран
        }
        if (wait > 0) {
            wait--;
            return;
        }
        try {
            next();
        } catch (Throwable t) {
            check(false, "шаг " + step + ": " + t);
            ChaosShard.LOG.error("[clienttest] шаг {}", step, t);
            step++;
            wait = 20;
        }
    }

    private void next() throws Exception {
        switch (step) {
            case 0:
                if (!(mc.currentScreen instanceof GuiMainMenu)) {
                    return;
                }
                line("=== Осколок Хаоса — клиентский прогон ===");
                mc.gameSettings.pauseOnLostFocus = false;
                mc.gameSettings.chatVisibility = net.minecraft.entity.player.EntityPlayer.EnumChatVisibility.HIDDEN;
                try {
                    org.lwjgl.opengl.Display.setDisplayMode(new org.lwjgl.opengl.DisplayMode(1600, 900));
                    ReflectionHelper.findMethod(Minecraft.class, "resize", "func_71370_a", int.class, int.class).invoke(mc, 1600, 900);
                } catch (Throwable t) {
                    line("  окно 1600x900 не задалось: " + t);
                }
                check(true, "главное меню открылось");
                assets();
                wait = 40;
                step++;
                return;
            case 1:
                shot = "01_menu";
                wait = 10;
                step++;
                return;
            case 2: {
                WorldSettings ws = new WorldSettings(4242L, GameType.CREATIVE, false, false, WorldType.FLAT);
                ws.enableCommands();
                mc.launchIntegratedServer("chaosshard_clienttest", "chaosshard_clienttest", ws);
                step++;
                return;
            }
            case 3:
                if (mc.player == null || mc.world == null || mc.getIntegratedServer() == null) {
                    return;
                }
                if (mc.currentScreen != null) {
                    mc.displayGuiScreen(null);
                    return;
                }
                check(true, "мир загружен");
                wait = 100;
                step++;
                return;
            case 4:
                onServer(this::buildShowcase);
                wait = 80;
                step++;
                return;
            case 5:
                shot = "02_blocks";
                wait = 10;
                step++;
                return;
            case 6:
                onServer(this::turnBack);
                wait = 40;
                step++;
                return;
            case 7:
                shot = "03_entities";
                wait = 10;
                step++;
                return;
            case 8:
                onServer(this::clearEntities);
                onServer((s2, w2, p2) -> {
                    ru.death.chaosshard.spell.SpellGlyphs.set(p2, ru.death.chaosshard.spell.Spell.SPROUT, 0,
                            ru.death.chaosshard.spell.SpellGlyph.POTENT.ordinal());
                    ru.death.chaosshard.spell.SpellHeat.set(p2, 70, 0);
                    ru.death.chaosshard.spell.SpellData.debugSet(p2, ru.death.chaosshard.spell.Spell.SPROUT, 1, 2);
                });
                magic(0);
                step++;
                return;
            case 9:
                shot = "04_grimoire_spells";
                wait = 5;
                step++;
                return;
            case 10:
                magic(1);
                step++;
                return;
            case 11:
                shot = "05_grimoire_rituals";
                wait = 5;
                step++;
                return;
            case 12: {
                // страница ритуала: Чаша рядом, костной муки не хватает, эссенция есть
                onServer((s, w, p) -> {
                    w.setBlockState(new net.minecraft.util.math.BlockPos(p).add(2, 0, 0), ru.death.chaosshard.init.ModBlocks.RITUAL_BOWL.getDefaultState());
                    p.inventory.addItemStackToInventory(new ItemStack(net.minecraft.init.Items.DYE, 5, 15));
                    p.inventory.addItemStackToInventory(new ItemStack(ModItems.CHAOS_ESSENCE, 3));
                });
                ru.death.chaosshard.client.magic.GuiGrimoireMagic.testState(1,
                        ru.death.chaosshard.client.magic.GuiGrimoireMagic.shownRitualIndex(ru.death.chaosshard.ritual.Ritual.GROWTH), 0);
                wait = 20;
                step++;
                return;
            }
            case 13:
                shot = "06_grimoire_ritual_page";
                wait = 5;
                step++;
                return;
            case 14:
                magic(2);
                // страница слуги: призыв, подношения и «Сложить в Чашу» (Чаша ещё рядом)
                ru.death.chaosshard.client.magic.GuiGrimoireMagic.testState(2, -1, 0, 5);
                step++;
                return;
            case 15:
                shot = "07_grimoire_servant_page";
                wait = 5;
                step++;
                return;
            case 16:
                onServer((s, w, p) -> w.setBlockToAir(new net.minecraft.util.math.BlockPos(p).add(2, 0, 0)));
                ru.death.chaosshard.client.magic.GuiSpellWheel.testHold = true;
                mc.displayGuiScreen(new ru.death.chaosshard.client.magic.GuiSpellWheel(mc.player.getHeldItemMainhand()));
                wait = 15;
                step++;
                return;
            case 17:
                shot = "08_spell_wheel";
                wait = 5;
                step++;
                return;
            case 18:
                ru.death.chaosshard.client.magic.GuiSpellWheel.testHold = false;
                mc.displayGuiScreen(null);
                onServer(() -> open(ru.death.chaosshard.heart.HeartGuiHandler.HEART, heart));
                wait = 20;
                step++;
                return;
            case 19:
                check(mc.currentScreen != null && mc.currentScreen.getClass().getSimpleName().contains("Heart"), "окно Сердца открылось: " + name(mc.currentScreen));
                shot = "09_heart";
                wait = 5;
                step++;
                return;
            case 20:
                mc.displayGuiScreen(null);
                onServer(() -> open(ru.death.chaosshard.heart.HeartGuiHandler.ANCHOR, anchor));
                wait = 20;
                step++;
                return;
            case 21:
            case 22:
            case 23:
            case 24:
            case 25:
            case 26:
            case 27:
            case 28: {
                int t = (step - 21) / 2;
                if ((step - 21) % 2 == 0) {
                    if (t == 0) {
                        check(mc.currentScreen instanceof ru.death.chaosshard.anchor.client.GuiAnchor, "окно Якоря открылось: " + name(mc.currentScreen));
                    }
                    if (mc.currentScreen instanceof ru.death.chaosshard.anchor.client.GuiAnchor) {
                        ReflectionHelper.findField(ru.death.chaosshard.anchor.client.GuiAnchor.class, "tab").setInt(mc.currentScreen, t);
                        mc.currentScreen.initGui();
                    }
                    wait = 10;
                    step++;
                } else {
                    shot = "1" + t + "_anchor_tab" + t;
                    wait = 5;
                    step = step == 28 ? 30 : step + 1;
                }
                return;
            }
            case 30:
                mc.displayGuiScreen(null);
                onServer(this::buildEnchanter);
                wait = 30;
                step = 29;
                return;
            case 29:
                // стол ставится тиком раньше: окно открывается, когда клиент уже получил блок с плиткой
                onServer(() -> open(ru.death.chaosshard.heart.HeartGuiHandler.ENCHANTER, enchanter));
                wait = 20;
                step = 31;
                return;
            case 31: {
                boolean ok = mc.currentScreen instanceof ru.death.chaosshard.enchant.client.GuiChaosEnchanter;
                check(ok, "окно Стола Хаоса открылось: " + name(mc.currentScreen));
                check(ru.death.chaosshard.enchant.EnchantKnowledge.client.contains("minecraft:sharpness"),
                        "клиент знает изученную Остроту: " + ru.death.chaosshard.enchant.EnchantKnowledge.client);
                List<String> missing = new ArrayList<>();
                int all = 0;
                for (net.minecraft.enchantment.Enchantment en : ForgeRegistries.ENCHANTMENTS) {
                    all++;
                    if (ru.death.chaosshard.enchant.client.GuiChaosEnchanter.description(en) == null) {
                        missing.add(String.valueOf(en.getRegistryName()));
                    }
                }
                check(missing.isEmpty(), "описания зачарований: " + (all - missing.size()) + " из " + all
                        + (missing.isEmpty() ? "" : ", нет у " + missing));
                String sharp = ru.death.chaosshard.enchant.client.GuiChaosEnchanter.description(net.minecraft.init.Enchantments.SHARPNESS);
                line("  описание Остроты: " + sharp);
                if (ok) {
                    java.lang.reflect.Method pick = ru.death.chaosshard.enchant.client.GuiChaosEnchanter.class
                            .getDeclaredMethod("pick", net.minecraft.enchantment.Enchantment.class);
                    pick.setAccessible(true);
                    pick.invoke(mc.currentScreen, net.minecraft.init.Enchantments.SHARPNESS);
                }
                shot = "15_enchanter";
                wait = 5;
                step++;
                return;
            }
            case 32:
                if (mc.currentScreen instanceof ru.death.chaosshard.enchant.client.GuiChaosEnchanter) {
                    ReflectionHelper.findField(ru.death.chaosshard.enchant.client.GuiChaosEnchanter.class, "tab").setInt(mc.currentScreen, 1);
                    mc.currentScreen.initGui();
                    java.lang.reflect.Method pick = ru.death.chaosshard.enchant.client.GuiChaosEnchanter.class
                            .getDeclaredMethod("pick", net.minecraft.enchantment.Enchantment.class);
                    pick.setAccessible(true);
                    pick.invoke(mc.currentScreen, net.minecraft.init.Enchantments.FORTUNE);
                }
                wait = 10;
                step++;
                return;
            case 33:
                shot = "16_enchanter_research";
                wait = 5;
                step = 34;
                return;
            case 34:
                mc.displayGuiScreen(null);
                onServer((s2, w, p) -> {
                    BlockPos c = origin.add(-28, 0, -30);
                    for (BlockPos q : BlockPos.getAllInBox(c.add(-2, 0, -2), c.add(2, 3, 2))) {
                        w.setBlockToAir(q);
                    }
                    w.setBlockState(c.down(), net.minecraft.init.Blocks.STONE.getDefaultState(), 2);
                    w.setBlockState(c, net.minecraft.init.Blocks.CHEST.getDefaultState(), 2);
                    w.setBlockState(c.up(), ModBlocks.PULL_BEETLE.getDefaultState(), 2);
                    p.connection.setPlayerLocation(c.getX() + 0.5, c.getY() + 0.4, c.getZ() - 1.1, 0F, 38F);
                });
                wait = 60;
                step++;
                return;
            case 35:
                shot = "17_pull_beetle";
                wait = 5;
                step = 36;
                return;
            case 36:
                // «Моя свита» в Гримуаре: двое при мне, один отозван; заодно логово для окна (блок должен успеть дойти до клиента)
                onServer((s2, w, p) -> {
                    BlockPos lc = origin.add(-24, 0, -30);
                    w.setBlockState(lc.down(), net.minecraft.init.Blocks.STONE.getDefaultState(), 2);
                    w.setBlockState(lc, ModBlocks.LAIR.getDefaultState(), 3);
                    net.minecraft.tileentity.TileEntity lte = w.getTileEntity(lc);
                    if (lte instanceof ru.death.chaosshard.lair.TileLair) {
                        ((ru.death.chaosshard.lair.TileLair) lte).setOwner(p);
                        ((ru.death.chaosshard.lair.TileLair) lte).setLevel(2);
                    }
                    BlockPos at = new BlockPos(p).add(2, 0, 2);
                    ru.death.chaosshard.servant.Servants.spawn(p, ru.death.chaosshard.servant.Servants.Kind.HUSK, at);
                    ru.death.chaosshard.servant.Servants.spawn(p, ru.death.chaosshard.servant.Servants.Kind.BONE, at.add(1, 0, 0));
                    net.minecraft.entity.EntityLiving m = ru.death.chaosshard.servant.Servants.spawn(p, ru.death.chaosshard.servant.Servants.Kind.MINER, at.add(-1, 0, 0));
                    ru.death.chaosshard.servant.Retinue.view(p);
                    if (m != null) {
                        ru.death.chaosshard.servant.Retinue.stash(p, m.getUniqueID());
                    }
                });
                ru.death.chaosshard.client.magic.GuiGrimoireMagic.testState(2, -1, 0, 4);
                mc.displayGuiScreen(new ru.death.chaosshard.client.magic.GuiGrimoireMagic(new ItemStack(ModItems.GRIMOIRE)));
                wait = 40;
                step++;
                return;
            case 37:
                shot = "18_retinue";
                wait = 5;
                step = 38;
                return;
            case 38:
                // окно логова: Башня, рост до Цитадели
                mc.displayGuiScreen(null);
                onServer((s2, w, p) -> {
                    BlockPos c = origin.add(-24, 0, -30);
                    p.openGui(ru.death.chaosshard.ChaosShard.INSTANCE, ru.death.chaosshard.heart.HeartGuiHandler.LAIR, w, c.getX(), c.getY(), c.getZ());
                });
                wait = 50;
                step++;
                return;
            case 39:
                shot = "19_lair";
                wait = 5;
                step = 40;
                return;
            case 40: {
                mc.displayGuiScreen(null);
                GuiContainerCreative gui = new GuiContainerCreative(mc.player);
                mc.displayGuiScreen(gui);
                java.lang.reflect.Method m = ReflectionHelper.findMethod(GuiContainerCreative.class, "setCurrentCreativeTab", "func_147050_b", CreativeTabs.class);
                m.invoke(gui, ru.death.chaosshard.ChaosTab.TAB);
                wait = 15;
                step++;
                return;
            }
            case 41:
                shot = "20_creative";
                wait = 5;
                step++;
                return;
            case 42: {
                if (mc.currentScreen instanceof GuiContainerCreative) {
                    ReflectionHelper.findField(GuiContainerCreative.class, "currentScroll", "field_147067_x").setFloat(mc.currentScreen, 1.0F);
                    ((GuiContainerCreative.ContainerCreative) ((GuiContainerCreative) mc.currentScreen).inventorySlots).scrollTo(1.0F);
                }
                wait = 10;
                step++;
                return;
            }
            case 43:
                shot = "21_creative_end";
                wait = 5;
                step++;
                return;
            case 44:
                mc.displayGuiScreen(null);
                onServer(this::trophies);
                wait = 60;
                step++;
                return;
            case 45:
                shot = "30_trophies";
                wait = 30;
                step++;
                return;
            case 46:
                shot = "31_trophies_turned";
                wait = 5;
                step++;
                return;
            case 47:
                // гибель Светоча: колено, свет уходит к вершине Опоры, тело тает (и сцена падения)
                onServer(this::heroDeath);
                step++;
                return;
            case 48:
                if (clientDying() < 18) {
                    return;   // снимки — по тикам гибели, которые прислал сервер, а не по часам клиента
                }
                shot = "32_hero_kneel";
                step++;
                return;
            case 49:
                if (clientDying() >= 0 && clientDying() < 40) {
                    return;   // -1: уже растаял — снять что есть
                }
                shot = "33_hero_light";
                step++;
                return;
            case 50:
                if (clientDying() >= 0 && clientDying() < 72) {
                    return;   // -1: уже растаял — снять что есть
                }
                shot = "34_hero_dissolve";
                wait = 50;
                step++;
                return;
            case 51:
                onServer(this::heroGone);
                wait = 10;
                step++;
                return;
            case 52: {
                // остальные четверо: у каждого своя деталь гибели — снимок на середине
                if (extra >= OTHERS.length) {
                    step = 55;
                    return;
                }
                testHero = OTHERS[extra];
                onServer(this::heroDeath);
                step++;
                return;
            }
            case 53:
                if (clientDying() < 34) {
                    return;
                }
                shot = (35 + extra) + "_hero_" + testHero.id();
                step++;
                return;
            case 54:
                if (clientDying() >= 0) {
                    return;
                }
                extra++;
                wait = 10;
                step = 52;
                return;
            case 55:
                if (ru.death.chaosshard.cutscene.client.CutsceneClient.active()) {
                    return;   // досмотреть сцену падения Опоры
                }
                onServer(this::graveShow);
                wait = 40;
                step++;
                return;
            case 56:
                check(mc.world.getBlockState(graveAt).getBlock() == ModBlocks.GRAVE, "могила видна клиенту");
                shot = "40_grave";
                step++;
                return;
            case 57:
                onServer(this::beastShow);
                wait = 40;
                step++;
                return;
            case 58:
                shot = "42_beasts";
                wait = 10;
                step++;
                return;
            case 59:
                onServer((s2, w2, p2) -> p2.connection.setPlayerLocation(graveAt.getX() + 4.5, graveAt.getY() + 1.6, graveAt.getZ() - 4.0, 90F, 30F));
                wait = 20;
                step++;
                return;
            case 60:
                shot = "43_beasts_top";
                wait = 5;
                step++;
                return;
            case 61:
                // Хаск вплотную: модель, лапки из пасти, свечение
                onServer((s2, w2, p2) -> {
                    w2.setWorldTime(6000);   // днём видно шкуру; свечение пульсирует и так
                    p2.connection.setPlayerLocation(graveAt.getX() + 2.4, graveAt.getY() - 0.05, graveAt.getZ() - 7.6, 120F, 8F);
                });
                wait = 20;
                step++;
                return;
            case 62:
                check(huskId >= 0 && mc.world.getEntityByID(huskId) != null, "Хаск виден клиенту");
                shot = "44_husk";
                wait = 5;
                step++;
                return;
            case 63: {
                Entity h = mc.world.getEntityByID(huskId);
                if (h instanceof EntityLiving) {
                    ((EntityLiving) h).swingArm(net.minecraft.util.EnumHand.MAIN_HAND);
                }
                wait = 2;
                step++;
                return;
            }
            case 64:
                shot = "45_husk_attack";
                wait = 5;
                step++;
                return;
            case 65:
                // торговец: спереди, со спины (рюкзак) и окно торговли
                onServer((s2, w2, p2) -> {
                    w2.setWorldTime(6000);
                    // своя площадка прямо в воздухе: в Преддверии под ногами может быть пустота
                    BlockPos at = new BlockPos(p2).add(12, 0, 0);
                    for (int dx = -3; dx <= 3; dx++) for (int dz = -4; dz <= 4; dz++) {
                        w2.setBlockState(at.add(dx, -1, dz), net.minecraft.init.Blocks.GRASS.getDefaultState(), 2);
                        for (int dy = 0; dy < 4; dy++) w2.setBlockToAir(at.add(dx, dy, dz));
                    }
                    ru.death.chaosshard.merchant.EntityMerchant m = ru.death.chaosshard.merchant.Merchant.summon(w2, at, p2.getUniqueID());
                    if (m == null) {
                        mc.addScheduledTask(() -> check(false, "торговцу негде встать"));
                        return;
                    }
                    m.setNoAI(true);
                    m.rotationYaw = m.renderYawOffset = m.rotationYawHead = m.prevRotationYawHead = 0F;
                    merchantId = m.getEntityId();
                    // встал там, где нашлось место у «Якоря», — камеру ставим к нему
                    merchantAt = new BlockPos(m.posX, m.posY, m.posZ);
                    p2.connection.setPlayerLocation(m.posX, m.posY, m.posZ + 3.2, 180F, 12F);
                });
                wait = 40;
                step++;
                return;
            case 66:
                check(merchantId >= 0 && mc.world.getEntityByID(merchantId) != null, "торговец виден клиенту");
                shot = "46_merchant";
                wait = 5;
                step++;
                return;
            case 67:
                onServer((s2, w2, p2) -> p2.connection.setPlayerLocation(merchantAt.getX() - 1.6, merchantAt.getY() + 0.4, merchantAt.getZ() - 2.6, -30F, 18F));
                wait = 20;
                step++;
                return;
            case 68:
                shot = "47_merchant_back";
                wait = 5;
                step++;
                return;
            case 69:
                onServer((s2, w2, p2) -> {
                    p2.connection.setPlayerLocation(merchantAt.getX() + 0.5, merchantAt.getY(), merchantAt.getZ() + 2.5, 180F, 12F);
                    ru.death.chaosshard.merchant.MerchantData.get(w2).add(p2.getUniqueID(), 137);
                    for (net.minecraft.item.Item it : net.minecraft.item.Item.REGISTRY) {
                        int k = ru.death.chaosshard.merchant.Merchant.lycKind(new ItemStack(it));
                        if (k >= 0 && p2.inventory.getFirstEmptyStack() >= 0 && ru.death.chaosshard.merchant.Merchant.lots(p2).size() < 5) {
                            p2.inventory.addItemStackToInventory(new ItemStack(it, k == 3 ? 1 : 6));
                        }
                    }
                    Entity e = w2.getEntityByID(merchantId);
                    if (e instanceof ru.death.chaosshard.merchant.EntityMerchant) {
                        ru.death.chaosshard.merchant.Merchant.open(p2, (ru.death.chaosshard.merchant.EntityMerchant) e, true);
                    }
                });
                wait = 40;
                step++;
                return;
            case 70:
                check(mc.currentScreen instanceof ru.death.chaosshard.merchant.client.GuiMerchant, "окно торговца открыто: " + name(mc.currentScreen));
                shot = "48_merchant_gui";
                wait = 5;
                step++;
                return;
            case 71:
                // окно Алтаря Прорыва: подношения Взора Нити, четыре шпиля
                mc.displayGuiScreen(null);
                onServer((s2, w2, p2) -> {
                    BlockPos alt = merchantAt.add(0, 0, -6);
                    for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
                        w2.setBlockState(alt.add(dx, -1, dz), net.minecraft.init.Blocks.STONE.getDefaultState(), 2);
                        for (int dy = 0; dy < 4; dy++) w2.setBlockToAir(alt.add(dx, dy, dz));
                    }
                    w2.setBlockState(alt, ru.death.chaosshard.init.ModBlocks.BREACH_ALTAR.getDefaultState(), 3);
                    for (BlockPos sp : ru.death.chaosshard.breach.BreachRitual.pillars(alt)) {
                        w2.setBlockState(sp, ru.death.chaosshard.init.ModBlocks.RITUAL_SPIRE.getDefaultState().withProperty(
                                ru.death.chaosshard.breach.BlockRitualSpire.HALF, ru.death.chaosshard.breach.BlockRitualSpire.Half.LOWER), 3);
                        w2.setBlockState(sp.up(), ru.death.chaosshard.init.ModBlocks.RITUAL_SPIRE.getDefaultState().withProperty(
                                ru.death.chaosshard.breach.BlockRitualSpire.HALF, ru.death.chaosshard.breach.BlockRitualSpire.Half.UPPER), 3);
                    }
                    Object te = w2.getTileEntity(alt);
                    if (te instanceof ru.death.chaosshard.breach.TileBreachAltar) {
                        ru.death.chaosshard.breach.TileBreachAltar t = (ru.death.chaosshard.breach.TileBreachAltar) te;
                        t.inv.setStackInSlot(0, new ItemStack(ru.death.chaosshard.init.ModItems.CHAOS_ESSENCE, 4));
                        t.inv.setStackInSlot(1, new ItemStack(net.minecraft.init.Items.ENDER_EYE, 2));
                        t.inv.setStackInSlot(2, new ItemStack(ru.death.chaosshard.init.ModItems.VEIL_SHARD, 2));
                    }
                    p2.inventory.addItemStackToInventory(new ItemStack(ru.death.chaosshard.init.ModItems.GRIMOIRE));
                    p2.connection.setPlayerLocation(alt.getX() + 0.5, alt.getY(), alt.getZ() + 3.5, 180F, 30F);
                    altarAt = alt;
                });
                wait = 40;
                step++;
                return;
            case 72:
                // окно — когда Алтарь уже дошёл до клиента (иначе на клиенте ещё нет его плитки)
                onServer((s2, w2, p2) -> p2.openGui(ru.death.chaosshard.ChaosShard.INSTANCE, ru.death.chaosshard.heart.HeartGuiHandler.ALTAR,
                        w2, altarAt.getX(), altarAt.getY(), altarAt.getZ()));
                wait = 20;
                step++;
                return;
            case 73:
                check(mc.currentScreen instanceof ru.death.chaosshard.breach.client.GuiBreachAltar, "окно Алтаря открыто: " + name(mc.currentScreen));
                shot = "49_altar_gui";
                wait = 5;
                step++;
                return;
            case 74:
                mc.displayGuiScreen(null);
                shot = "50_altar_world";
                wait = 5;
                step++;
                return;
            case 75:
                // сеть Живого Ядра: Корень, Отросток, Кокон и Жуки-переносчики на сундуке со всех сторон
                onServer((s2, w2, p2) -> {
                    BlockPos c = altarAt.add(0, 0, -8);
                    for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
                        w2.setBlockState(c.add(dx, -1, dz), net.minecraft.init.Blocks.STONE.getDefaultState(), 2);
                        for (int dy = 0; dy < 5; dy++) w2.setBlockToAir(c.add(dx, dy, dz));
                    }
                    // Корень сбоку от генератора и Отросток на нём (отводы со шляпками), одинокий Корень врастает в пол
                    w2.setBlockState(c.add(-3, 0, 0), ru.death.chaosshard.init.ModBlocks.DEFILED_GENERATOR.getDefaultState(), 3);
                    w2.setBlockState(c.add(-4, 0, 0), ru.death.chaosshard.init.ModBlocks.CORE_ROOT.getDefaultState(), 3);
                    w2.setBlockState(c.add(-3, 1, 0), ru.death.chaosshard.init.ModBlocks.CORE_SPROUT.getDefaultState(), 3);
                    w2.setBlockState(c.add(-2, 0, 1), ru.death.chaosshard.init.ModBlocks.CORE_ROOT.getDefaultState(), 3);
                    // три Кокона срослись: двое рядом и один сверху
                    w2.setBlockState(c.add(2, 0, 0), ru.death.chaosshard.init.ModBlocks.CORE_COCOON.getDefaultState(), 3);
                    w2.setBlockState(c.add(3, 0, 0), ru.death.chaosshard.init.ModBlocks.CORE_COCOON.getDefaultState(), 3);
                    w2.setBlockState(c.add(3, 1, 0), ru.death.chaosshard.init.ModBlocks.CORE_COCOON.getDefaultState(), 3);
                    w2.setBlockState(c.add(0, 1, 0), net.minecraft.init.Blocks.CHEST.getDefaultState(), 3);
                    w2.setBlockState(c.add(0, 0, 0), net.minecraft.init.Blocks.STONE.getDefaultState(), 3);
                    for (net.minecraft.util.EnumFacing f : new net.minecraft.util.EnumFacing[]{net.minecraft.util.EnumFacing.UP, net.minecraft.util.EnumFacing.SOUTH, net.minecraft.util.EnumFacing.EAST, net.minecraft.util.EnumFacing.WEST}) {
                        w2.setBlockState(c.add(0, 1, 0).offset(f), ru.death.chaosshard.init.ModBlocks.CARRIER_BEETLE.getDefaultState()
                                .withProperty(ru.death.chaosshard.core.BlockCarrierBeetle.FACING, f), 3);
                    }
                    w2.setBlockState(c.add(0, 0, 2), ru.death.chaosshard.init.ModBlocks.CARRIER_BEETLE.getDefaultState()
                            .withProperty(ru.death.chaosshard.core.BlockCarrierBeetle.FACING, net.minecraft.util.EnumFacing.UP), 3);
                    p2.connection.setPlayerLocation(c.getX() + 0.5, c.getY(), c.getZ() + 4.5, 180F, 20F);
                    netAt = c;
                });
                wait = 40;
                step++;
                return;
            case 76: {
                if (netPhase > 0) {
                    // крупные планы: Корень и Отросток у генератора, потом Коконы
                    netPhase++;
                    if (netPhase == 2) {
                        onServer((s2, w2, p2) -> p2.connection.setPlayerLocation(netAt.getX() - 2.3, netAt.getY() + 0.6, netAt.getZ() + 2.4, 150F, 28F));
                        wait = 25;
                    } else if (netPhase == 3) {
                        shot = "51b_core_links";
                        wait = 5;
                    } else if (netPhase == 4) {
                        onServer((s2, w2, p2) -> p2.connection.setPlayerLocation(netAt.getX() + 3.0, netAt.getY() + 0.8, netAt.getZ() + 2.6, 170F, 25F));
                        wait = 25;
                    } else {
                        shot = "51c_cocoon_dock";
                        wait = 5;
                        step++;
                    }
                    return;
                }
                netPhase = 1;
                net.minecraft.world.World cw = mc.world;
                IBlockState root = cw.getBlockState(netAt.add(-4, 0, 0)).getActualState(cw, netAt.add(-4, 0, 0));
                IBlockState sprout = cw.getBlockState(netAt.add(-3, 1, 0)).getActualState(cw, netAt.add(-3, 1, 0));
                IBlockState lone = cw.getBlockState(netAt.add(-2, 0, 1)).getActualState(cw, netAt.add(-2, 0, 1));
                IBlockState coc = cw.getBlockState(netAt.add(2, 0, 0)).getActualState(cw, netAt.add(2, 0, 0));
                IBlockState cocR = cw.getBlockState(netAt.add(3, 0, 0)).getActualState(cw, netAt.add(3, 0, 0));
                check(root.getValue(ru.death.chaosshard.core.BlockNetLink.SIDE[EnumFacing.EAST.getIndex()])
                        && !root.getValue(ru.death.chaosshard.core.BlockNetLink.SIDE[EnumFacing.WEST.getIndex()]), "Корень тянет отвод к генератору и только к нему: " + root);
                check(sprout.getValue(ru.death.chaosshard.core.BlockNetLink.SIDE[EnumFacing.DOWN.getIndex()]), "Отросток тянет отвод вниз к генератору: " + sprout);
                boolean none = true;
                for (EnumFacing f : EnumFacing.VALUES) none &= !lone.getValue(ru.death.chaosshard.core.BlockNetLink.SIDE[f.getIndex()]);
                check(none, "у одинокого Корня отводов нет (в модели он врастает в пол)");
                check(coc.getValue(ru.death.chaosshard.core.BlockCocoon.EAST) && cocR.getValue(ru.death.chaosshard.core.BlockCocoon.WEST)
                        && cocR.getValue(ru.death.chaosshard.core.BlockCocoon.UP) && !coc.getValue(ru.death.chaosshard.core.BlockCocoon.UP), "Коконы состыкованы: " + coc + " / " + cocR);
                AxisAlignedBB bb = cw.getBlockState(netAt.add(-4, 0, 0)).getBoundingBox(cw, netAt.add(-4, 0, 0));
                check(bb.maxX > 0.99 && bb.minX > 0.2, "рамка Корня: узел и отвод к генератору " + bb);
                shot = "51_core_net";
                wait = 5;
                return;
            }
            case 77:
                onServer((s2, w2, p2) -> p2.openGui(ru.death.chaosshard.ChaosShard.INSTANCE, ru.death.chaosshard.heart.HeartGuiHandler.BEETLE,
                        w2, netAt.getX(), netAt.getY() + 2, netAt.getZ()));
                wait = 20;
                step++;
                return;
            case 78:
                check(mc.currentScreen instanceof ru.death.chaosshard.core.client.GuiCarrierBeetle, "окно жука открыто: " + name(mc.currentScreen));
                shot = "52_beetle_gui";
                wait = 5;
                step++;
                return;
            case 79:
                mc.displayGuiScreen(null);
                // Жилодрев: три взрослых дерева из разных зёрен на корке Преддверия и Росток рядом
                onServer((s2, w2, p2) -> {
                    BlockPos c = netAt.add(0, 0, -24);
                    for (int dx = -14; dx <= 14; dx++) for (int dz = -8; dz <= 8; dz++) {
                        w2.setBlockState(c.add(dx, -1, dz), ru.death.chaosshard.init.ModBlocks.CHAOS_CRUST.getDefaultState(), 2);
                        for (int dy = 0; dy < 20; dy++) w2.setBlockToAir(c.add(dx, dy, dz));
                    }
                    long[] seeds = {101L, 2024L, 77777L};
                    for (int i = 0; i < 3; i++) {
                        BlockPos t = c.add(-9 + i * 9, 0, 0);
                        w2.setBlockState(t, ru.death.chaosshard.init.ModBlocks.ZHILODREV.getDefaultState(), 3);
                        ru.death.chaosshard.core.TileZhilodrev tz = (ru.death.chaosshard.core.TileZhilodrev) w2.getTileEntity(t);
                        tz.plant(p2.getUniqueID(), seeds[i], 1F);
                        tz.growAll();
                    }
                    BlockPos sp = c.add(0, 0, 6);
                    w2.setBlockState(sp, ru.death.chaosshard.init.ModBlocks.ZHILODREV.getDefaultState(), 3);
                    // Желудок (сытый) и четыре ступени Целебного бутона
                    w2.setBlockState(c.add(-4, 0, 7), ru.death.chaosshard.init.ModBlocks.STOMACH.getDefaultState()
                            .withProperty(ru.death.chaosshard.core.BlockStomach.FED, true), 3);
                    ((ru.death.chaosshard.core.TileStomach) w2.getTileEntity(c.add(-4, 0, 7))).insert(new ItemStack(net.minecraft.init.Items.BONE, 64));
                    for (int i = 0; i < 4; i++) {
                        w2.setBlockState(c.add(2 + i, 0, 7), ru.death.chaosshard.init.ModBlocks.HEAL_BUD.getDefaultState()
                                .withProperty(ru.death.chaosshard.core.BlockHealBud.AGE, i), 3);
                    }
                    // Коконы-брюшки по заполнению сети: мембрана от тусклой до горящей
                    for (int i = 0; i < 5; i++) {
                        w2.setBlockState(c.add(-6 + i * 2, 0, 9), ru.death.chaosshard.init.ModBlocks.CORE_COCOON.getDefaultState()
                                .withProperty(ru.death.chaosshard.core.BlockCocoon.FILL, i), 3);
                    }
                    // четыре Искроруна по стадиям обрастания 0..3, заряд растёт слева направо
                    for (int i = 0; i < 4; i++) {
                        ru.death.chaosshard.core.EntitySparkSheep sh = new ru.death.chaosshard.core.EntitySparkSheep(w2);
                        sh.setPositionAndRotation(c.getX() - 5.5 + i * 3.5, c.getY(), c.getZ() + 4.5, 270F, 0F);
                        sh.setRotationYawHead(270F);
                        sh.renderYawOffset = 270F;
                        sh.setNoAI(true);
                        sh.setStage(i);
                        sh.setCharge(sh.cap() * i / 4);
                        w2.spawnEntity(sh);
                    }
                    p2.connection.setPlayerLocation(c.getX() + 0.5, c.getY() + 3, c.getZ() + 17.5, 180F, 10F);
                });
                wait = 60;
                step++;
                return;
            case 80:
                shot = "53_zhilodrev";
                wait = 5;
                step++;
                return;
            case 81:
                // Искруны-тихоходки вблизи, сбоку: четыре стадии
                onServer((s2, w2, p2) -> {
                    BlockPos c = netAt.add(0, 0, -24);
                    p2.connection.setPlayerLocation(c.getX() - 2.0, c.getY(), c.getZ() + 12.0, 180F, 16F);
                });
                wait = 40;
                step++;
                return;
            case 82:
                shot = "54_iskrorun";
                wait = 5;
                step++;
                return;
            case 83:
                // Гримуар: подвкладка «Земля» у ритуалов, страница Расчистки (костных блоков «1–8×»)
                magic(1);
                ru.death.chaosshard.client.magic.GuiGrimoireMagic.testState(1,
                        ru.death.chaosshard.client.magic.GuiGrimoireMagic.shownRitualIndex(ru.death.chaosshard.ritual.Ritual.CLEARING), 0);
                step++;
                return;
            case 84:
                shot = "55_grimoire_clearing";
                wait = 5;
                step++;
                return;
            case 85:
                magic(3);
                ru.death.chaosshard.client.magic.GuiGrimoireMagic.testFlesh(-1);
                step++;
                return;
            case 86:
                shot = "56_flesh_net";
                wait = 5;
                step++;
                return;
            case 87:
                ru.death.chaosshard.client.magic.GuiGrimoireMagic.testFlesh(5);
                wait = 10;
                step++;
                return;
            case 88:
                shot = "57_flesh_tree";
                wait = 5;
                step++;
                return;
            case 89: {
                // Окно задачи-достижения в BQ: скрытые вехи дописываются в список клиента со значком и названием,
                // но в обычном окне достижений не появляются
                mc.displayGuiScreen(null);
                java.util.List<ResourceLocation> ids = java.util.Arrays.asList(
                        new ResourceLocation("chaosshard", "m/servant_bone"), new ResourceLocation("chaosshard", "m/star_pump"),
                        new ResourceLocation("chaosshard", "m/challenge_endless"), new ResourceLocation("minecraft", "end/elytra"));
                net.minecraft.advancements.AdvancementList list = mc.player.connection.getAdvancementManager().getAdvancementList();
                boolean hiddenBefore = list.getAdvancement(ids.get(0)) == null;
                int added = ru.death.chaosshard.quest.client.QuestAdvancementIcons.fill(ids);
                check(hiddenBefore, "веха «Костяной страж» до приписки скрыта от клиента (так BQ и рисовал «?»)");
                check(added >= 3, "приписано достижений для окна квестов: " + added);
                for (ResourceLocation id : ids) {
                    net.minecraft.advancements.Advancement a = list.getAdvancement(id);
                    net.minecraft.advancements.DisplayInfo d = a == null ? null : a.getDisplay();
                    String title = d == null ? null : d.getTitle().getUnformattedText();
                    check(d != null && !d.getIcon().isEmpty() && title != null && !title.startsWith("advancement."),
                            id + " → значок " + (d == null ? "нет" : d.getIcon().getItem().getRegistryName()) + ", «" + title + "», «"
                                    + (d == null ? "" : d.getDescription().getUnformattedText()) + "»");
                }
                net.minecraft.advancements.Advancement holder = list.getAdvancement(ru.death.chaosshard.quest.client.QuestAdvancementIcons.HOLDER);
                check(holder != null && holder.getDisplay() == null, "корень приписанных без значка: вкладки в окне достижений не будет");
                check(ru.death.chaosshard.quest.client.QuestAdvancementIcons.fill(ids) == 0, "повторный вызов ничего не дублирует");
                mc.displayGuiScreen(new net.minecraft.client.gui.advancements.GuiScreenAdvancements(mc.player.connection.getAdvancementManager()));
                wait = 10;
                step++;
                return;
            }
            case 90:
                shot = "58_advancements";
                wait = 5;
                step++;
                return;
            case 91:
            case 93:
            case 95: {
                // Окна квестов BetterQuesting (если мод есть в прогоне): задача-веха со значком и названием
                int[] quests = {170, 160, 103};
                if (!net.minecraftforge.fml.common.Loader.isModLoaded("betterquesting")) {
                    line("  BetterQuesting в прогоне нет, окна квестов пропущены");
                    step = 101;
                    return;
                }
                int q = quests[(step - 91) / 2];
                mc.displayGuiScreen(new betterquesting.client.gui2.GuiQuest(null, q));
                line("  окно квеста " + q + ": " + name(mc.currentScreen));
                wait = 20;
                step++;
                return;
            }
            case 92:
            case 94:
            case 96:
                shot = "59_bq_quest_" + new int[]{170, 160, 103}[(step - 92) / 2];
                wait = 5;
                step++;
                return;
            case 97:
            case 99: {
                // Книга квестов: глава открывается так, чтобы квесты стояли посередине (Акт 0 и самая широкая, Звёзды)
                int ql = step == 97 ? 0 : 3;
                java.lang.reflect.Field f = betterquesting.client.gui2.GuiQuestLines.class.getDeclaredField("selectedLineId");
                f.setAccessible(true);
                f.setInt(null, ql);
                mc.displayGuiScreen(new betterquesting.client.gui2.GuiQuestLines(null));
                line("  глава квестов " + ql + ": " + name(mc.currentScreen));
                wait = 20;
                step++;
                return;
            }
            case 98:
            case 100:
                shot = "60_bq_line_" + (step == 98 ? 0 : 3);
                wait = 5;
                step++;
                return;
            case 101: {
                if (net.minecraftforge.fml.common.Loader.isModLoaded("betterquesting")) {
                    net.minecraft.advancements.Advancement a = mc.player.connection.getAdvancementManager().getAdvancementList()
                            .getAdvancement(new ResourceLocation("chaosshard", "m/servant_upgrade3"));
                    check(a != null && a.getDisplay() != null, "окно BQ само дописало вехи из своих задач (m/servant_upgrade3: "
                            + (a == null ? "нет" : a.getDisplay().getTitle().getUnformattedText()) + ")");
                }
                mc.displayGuiScreen(null);
                mc.gameSettings.renderDistanceChunks = 12;
                mc.gameSettings.clouds = 0;
                onServer((s2, w2, p2) -> {
                    // столица целиком: город, улица, площадь, замок внутри
                    w2.setWorldTime(6000);
                    BlockPos at = new BlockPos(altarAt.getX() + 220, 12, altarAt.getZ());   // не на дне пустоты: под городом подземелье
                    long t0 = System.nanoTime();
                    ru.death.chaosshard.structure.OrderStructures.placeNow(w2, "capital", at, 0, 7L);
                    long ms = (System.nanoTime() - t0) / 1000000;
                    mc.addScheduledTask(() -> line("  столица построена за " + ms + " мс"));
                    capAt = at;
                    p2.setGameType(net.minecraft.world.GameType.SPECTATOR);
                    p2.connection.setPlayerLocation(at.getX() - 72, at.getY() + 66, at.getZ() - 92, -38F, 34F);
                });
                wait = 400;
                step++;
                return;
            }
            case 102:
            case 104:
            case 106:
            case 108:
            case 110:
            case 112:
            case 114:
                shot = "70_capital_" + (step - 102) / 2;
                wait = 5;
                step++;
                return;
            case 103:
            case 105:
            case 107:
            case 109:
            case 111:
            case 113: {
                // x, y, z от центра, поворот, наклон
                float[][] v = {{0.5F, 3, -55, 0, -3}, {0.5F, 7, -36, -30, 14}, {0.5F, 6, -4, 0, -12}, {0.5F, 5.2F, 26, 0, -4}, {45.5F, 2.5F, 10, 0, -4}, {-12, 11.2F, 31, 160, 8}};
                float[] q = v[(step - 103) / 2];
                onServer((s2, w2, p2) -> p2.connection.setPlayerLocation(capAt.getX() + q[0], capAt.getY() + q[1], capAt.getZ() + q[2], q[3], q[4]));
                wait = 160;
                step++;
                return;
            }
            case 115:
                finish();
                step++;
                return;
            default:
        }
    }

    private static String name(GuiScreen s) {
        return s == null ? "нет" : s.getClass().getSimpleName();
    }

    private void magic(int tab) throws Exception {
        ru.death.chaosshard.client.magic.GuiGrimoireMagic.testState(tab, -1, 0);
        mc.displayGuiScreen(new ru.death.chaosshard.client.magic.GuiGrimoireMagic(new ItemStack(ModItems.GRIMOIRE)));
        wait = 15;
    }

    private interface Job {
        void run(IntegratedServer s, WorldServer w, EntityPlayerMP p) throws Exception;
    }

    private void onServer(Job job) {
        IntegratedServer s = mc.getIntegratedServer();
        java.util.UUID id = mc.player.getUniqueID();
        s.addScheduledTask(() -> {
            try {
                EntityPlayerMP p = s.getPlayerList().getPlayerByUUID(id);
                job.run(s, p.getServerWorld(), p);
            } catch (Throwable t) {
                ChaosShard.LOG.error("[clienttest] на сервере", t);
                mc.addScheduledTask(() -> check(false, "на сервере: " + t));
            }
        });
    }

    private void onServer(Runnable r) {
        onServer((s, w, p) -> r.run());
    }

    private void open(int id, BlockPos at) {
        IntegratedServer s = mc.getIntegratedServer();
        EntityPlayerMP p = s.getPlayerList().getPlayerByUUID(mc.player.getUniqueID());
        if (id == ru.death.chaosshard.heart.HeartGuiHandler.ANCHOR && p.world.getTileEntity(at) instanceof ru.death.chaosshard.anchor.TileAnchor) {
            ((ru.death.chaosshard.anchor.TileAnchor) p.world.getTileEntity(at)).syncRec();
        }
        // окно с контейнером закрывается, если игрок дальше 8 блоков — встать рядом
        p.connection.setPlayerLocation(at.getX() + 0.5, at.getY() + 1, at.getZ() - 1.5, 0F, 30F);
        p.openGui(ChaosShard.INSTANCE, id, p.world, at.getX(), at.getY(), at.getZ());
    }

    /** Стол Хаоса в кольце полок: меч и лазурит внутри, Острота изучена. */
    private void buildEnchanter(IntegratedServer s, WorldServer w, EntityPlayerMP p) {
        BlockPos at = origin.add(-20, 0, -30);
        for (BlockPos q : BlockPos.getAllInBox(at.add(-3, 0, -3), at.add(3, 3, 3))) {
            w.setBlockToAir(q);
        }
        for (BlockPos q : BlockPos.getAllInBox(at.add(-3, -1, -3), at.add(3, -1, 3))) {
            w.setBlockState(q, net.minecraft.init.Blocks.STONE.getDefaultState(), 2);
        }
        int shelves = 0;
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if ((Math.abs(x) == 2 || Math.abs(z) == 2) && shelves < 16 && !(x == 0 && z == -2)) {
                    w.setBlockState(at.add(x, 0, z), net.minecraft.init.Blocks.BOOKSHELF.getDefaultState(), 2);
                    shelves++;
                }
            }
        }
        w.setBlockState(at, ModBlocks.CHAOS_ENCHANTER.getDefaultState(), 2);
        ru.death.chaosshard.enchant.TileChaosEnchanter t = (ru.death.chaosshard.enchant.TileChaosEnchanter) w.getTileEntity(at);
        t.inventory.setStackInSlot(0, new ItemStack(net.minecraft.init.Items.IRON_SWORD));
        t.inventory.setStackInSlot(1, new ItemStack(net.minecraft.init.Items.DYE, 32, 4));
        ru.death.chaosshard.enchant.EnchantKnowledge.learn(p, net.minecraft.init.Enchantments.SHARPNESS);
        ru.death.chaosshard.enchant.EnchantKnowledge.learn(p, net.minecraft.init.Enchantments.UNBREAKING);
        ru.death.chaosshard.enchant.EnchantKnowledge.learn(p, net.minecraft.init.Enchantments.SMITE);
        float power = ru.death.chaosshard.enchant.EnchanterLogic.shelfPower(w, at);
        mc.addScheduledTask(() -> check(power >= 15, "сила полок у Стола Хаоса: " + power));
        enchanter = at;
        p.connection.setPlayerLocation(at.getX() + 0.5, at.getY() + 1, at.getZ() - 1.5, 0F, 30F);
    }

    /** Все блоки мода рядами перед игроком, существа — позади. */
    private void buildShowcase(IntegratedServer s, WorldServer w, EntityPlayerMP p) {
        ru.death.chaosshard.thread.ThreadManager.setPoints(p, 100000);
        p.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(ModItems.GRIMOIRE));
        w.getGameRules().setOrCreateGameRule("doDaylightCycle", "false");
        w.getGameRules().setOrCreateGameRule("doMobSpawning", "false");
        w.setWorldTime(6000);
        origin = new BlockPos(p.posX, w.getHeight(p.getPosition()).getY(), p.posZ);
        int i = 0, placed = 0;
        List<String> bad = new ArrayList<>();
        for (Block b : ForgeRegistries.BLOCKS) {
            if (b.getRegistryName() == null || !Tags.MOD_ID.equals(b.getRegistryName().getNamespace())) {
                continue;
            }
            BlockPos at = origin.add(-12 + (i % 13) * 2, i / 13 * 2, 6 + (i / 13) * 2);
            i++;
            try {
                w.setBlockState(at, b.getDefaultState(), 2);
                if (b.hasTileEntity(b.getDefaultState()) && w.getTileEntity(at) == null) {
                    bad.add(b.getRegistryName() + " (нет плитки)");
                }
                placed++;
                if (b == ModBlocks.ISLAND_HEART) {
                    heart = at;
                } else if (b == ModBlocks.CHAOS_ANCHOR) {
                    anchor = at;
                    if (w.getTileEntity(at) instanceof ru.death.chaosshard.anchor.TileAnchor) {
                        ((ru.death.chaosshard.anchor.TileAnchor) w.getTileEntity(at)).setOwner(p);
                    }
                }
            } catch (Throwable t) {
                bad.add(b.getRegistryName() + ": " + t);
            }
        }
        if (heart == null) {
            heart = origin.add(0, 0, -30);
            w.setBlockState(heart, ModBlocks.ISLAND_HEART.getDefaultState(), 2);
        }
        if (anchor == null) {
            anchor = origin.add(4, 0, -30);
            w.setBlockState(anchor, ModBlocks.CHAOS_ANCHOR.getDefaultState(), 2);
        }
        final int n = placed;
        final List<String> b2 = bad;
        mc.addScheduledTask(() -> check(b2.isEmpty(), "блоки мода поставлены: " + n + (b2.isEmpty() ? "" : ", сбои: " + b2)));
        p.connection.setPlayerLocation(origin.getX() + 0.5, origin.getY() + 3, origin.getZ() - 6.5, 0F, 15F);
        p.capabilities.isFlying = true;
        p.sendPlayerAbilities();
        // существа — с другой стороны
        int k = 0;
        List<String> ents = new ArrayList<>();
        for (EntityEntry ee : ForgeRegistries.ENTITIES) {
            ResourceLocation id = ee.getRegistryName();
            if (id == null || !Tags.MOD_ID.equals(id.getNamespace())) {
                continue;
            }
            try {
                Entity en = EntityList.createEntityByIDFromName(id, w);
                if (!(en instanceof EntityLiving)) {
                    continue;
                }
                EntityLiving l = (EntityLiving) en;
                l.setLocationAndAngles(origin.getX() - 14 + k * 3.5, origin.getY(), origin.getZ() - 16, 0F, 0F);
                l.rotationYawHead = l.renderYawOffset = 0F;
                l.setNoAI(true);
                l.enablePersistence();
                w.spawnEntity(l);
                shown.add(l);
                ents.add(id.getPath());
                k++;
            } catch (Throwable t) {
                final String msg = id + ": " + t;
                mc.addScheduledTask(() -> check(false, "существо " + msg));
            }
        }
        mc.addScheduledTask(() -> line("  существа на снимке: " + ents));
    }

    /** Пять трофеев Светочей на подставках в ряд, камера вплотную. */
    private void trophies(IntegratedServer s, WorldServer w, EntityPlayerMP p) {
        BlockPos row = origin.add(0, 0, -40);
        for (int i = 0; i < 5; i++) {
            BlockPos at = row.add(-4 + i * 2, 0, 0);
            w.setBlockState(at.down(), net.minecraft.init.Blocks.STONE.getDefaultState(), 2);
            w.setBlockState(at, ModBlocks.TROPHY.getDefaultState().withProperty(ru.death.chaosshard.hero.BlockTrophy.HERO, i), 2);
        }
        p.connection.setPlayerLocation(row.getX() + 0.5, row.getY() + 0.6, row.getZ() - 4.2, 0F, 8F);
        // пустая рука, чтобы Гримуар не заслонял крайний трофей
        p.inventory.currentItem = 8;
        p.connection.sendPacket(new net.minecraft.network.play.server.SPacketHeldItemChange(8));
    }

    private BlockPos heroSpot;
    private ru.death.chaosshard.hero.Lightbearer testHero = ru.death.chaosshard.hero.Lightbearer.KAEL;
    private int extra;
    private static final ru.death.chaosshard.hero.Lightbearer[] OTHERS = {ru.death.chaosshard.hero.Lightbearer.IRENA,
            ru.death.chaosshard.hero.Lightbearer.VELMOR, ru.death.chaosshard.hero.Lightbearer.LIAN, ru.death.chaosshard.hero.Lightbearer.ELIS};

    /** Сколько тиков гаснет Светоч в мире клиента (-1 — его нет). */
    private int clientDying() {
        int d = -1;
        for (Entity e : mc.world.loadedEntityList) {
            if (e instanceof ru.death.chaosshard.hero.EntityHero && !e.isDead) {
                d = Math.max(d, ((ru.death.chaosshard.hero.EntityHero) e).dyingTicks());
            }
        }
        return d;
    }

    private void heroDeath(IntegratedServer s, WorldServer w, EntityPlayerMP p) {
        heroSpot = origin.add(24, 0, -40);
        // своя площадка: здесь край острова, без пола Светоч упал бы вниз
        for (BlockPos q : BlockPos.getAllInBox(heroSpot.add(-6, -1, -10), heroSpot.add(6, -1, 6))) {
            w.setBlockState(q, net.minecraft.init.Blocks.STONEBRICK.getDefaultState(), 2);
        }
        for (BlockPos q : BlockPos.getAllInBox(heroSpot.add(-6, 0, -10), heroSpot.add(6, 4, 6))) {
            w.setBlockToAir(q);
        }
        ru.death.chaosshard.hero.HeroData.Pillar pl = ru.death.chaosshard.hero.HeroData.get(w).of(testHero);
        pl.state = ru.death.chaosshard.hero.HeroData.STANDING;
        pl.entry = -1;
        pl.x = heroSpot.getX() + 9;
        pl.y = heroSpot.getY() - ru.death.chaosshard.structure.bp.VeilPillar.FLOOR - 1;
        pl.z = heroSpot.getZ() + 14;
        pl.heroAt = heroSpot;
        ru.death.chaosshard.hero.HeroData.get(w).markDirty();
        ru.death.chaosshard.hero.EntityHero h = new ru.death.chaosshard.hero.EntityHero(w);
        h.setup(testHero);
        h.setLocationAndAngles(heroSpot.getX() + 0.5, heroSpot.getY(), heroSpot.getZ() + 0.5, 180F, 0F);
        h.rotationYawHead = 180F;
        w.spawnEntity(h);
        pl.heroId = h.getUniqueID();
        p.connection.setPlayerLocation(heroSpot.getX() + 0.5, heroSpot.getY() + 0.1, heroSpot.getZ() - 5.5, 0F, 10F);
        h.setHealth(0.5F);
        h.hurtResistantTime = 0;
        h.attackEntityFrom(net.minecraft.util.DamageSource.causePlayerDamage(p).setDamageBypassesArmor(), 1.0E6F);
        if (h.getHealth() > 0) {
            h.setHealth(0);
            h.onDeath(net.minecraft.util.DamageSource.causePlayerDamage(p));
        }
        boolean dying = h.dying() && !h.isDead;
        String who = testHero.id();
        mc.addScheduledTask(() -> check(dying, "Светоч гаснет, а не исчезает сразу: " + who));
    }

    private BlockPos graveAt;

    /** Могила на площадке: камень с кристаллом, холм земли, огонёк. */
    private void graveShow(IntegratedServer s, WorldServer w, EntityPlayerMP p) {
        graveAt = heroSpot.add(0, 0, -4);
        for (net.minecraft.entity.item.EntityItem e : w.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class,
                new net.minecraft.util.math.AxisAlignedBB(heroSpot).grow(12))) {
            e.setDead();
        }
        w.setBlockState(graveAt, ModBlocks.GRAVE.getDefaultState(), 3);
        if (w.getTileEntity(graveAt) instanceof ru.death.chaosshard.death.TileGrave) {
            ((ru.death.chaosshard.death.TileGrave) w.getTileEntity(graveAt)).fill(p,
                    java.util.Collections.singletonList(new ItemStack(net.minecraft.init.Items.DIAMOND, 3)));
        }
        p.connection.setPlayerLocation(graveAt.getX() + 2.2, graveAt.getY() + 0.4, graveAt.getZ() + 2.6, 140F, 28F);
    }

    /** Заяц, кошка и тигр Хаоса в ряд, без разума, камера вплотную (смотреть текстуры и обгрызенное ухо зайца). */
    private void beastShow(IntegratedServer s, WorldServer w, EntityPlayerMP p) {
        w.setBlockToAir(graveAt);
        Entity[] beasts = {new ru.death.chaosshard.servant.EntityChaosBeast.Hare(w), new ru.death.chaosshard.servant.EntityChaosBeast.Cat(w),
                new ru.death.chaosshard.servant.EntityChaosBeast.Tiger(w)};
        for (int i = 0; i < beasts.length; i++) {
            EntityLiving b = (EntityLiving) beasts[i];
            b.setLocationAndAngles(graveAt.getX() + 0.5, graveAt.getY(), graveAt.getZ() - 1.5 - i * 2.4, 270F, 0F);
            b.rotationYawHead = b.renderYawOffset = 270F;
            b.setNoAI(true);
            b.enablePersistence();
            w.spawnEntity(b);
            shown.add(b);
        }
        // Хаск — четвёртым, с мечом (оружие в руке есть и на новой модели)
        ru.death.chaosshard.servant.entity.ServantEntities.Husk husk = new ru.death.chaosshard.servant.entity.ServantEntities.Husk(w);
        husk.setLocationAndAngles(graveAt.getX() + 0.5, graveAt.getY(), graveAt.getZ() - 1.5 - 3 * 2.4, 270F, 0F);
        husk.rotationYawHead = husk.renderYawOffset = 270F;
        husk.setItemStackToSlot(net.minecraft.inventory.EntityEquipmentSlot.MAINHAND, new ItemStack(net.minecraft.init.Items.IRON_SWORD));
        husk.setNoAI(true);
        husk.enablePersistence();
        w.spawnEntity(husk);
        shown.add(husk);
        huskId = husk.getEntityId();
        p.connection.setPlayerLocation(graveAt.getX() + 3.6, graveAt.getY() + 0.3, graveAt.getZ() - 4.0, 90F, 8F);
    }

    private volatile int huskId = -1;
    private volatile int merchantId = -1;
    private volatile BlockPos altarAt = BlockPos.ORIGIN;
    private volatile BlockPos netAt = BlockPos.ORIGIN;
    private int netPhase;
    private volatile BlockPos capAt = BlockPos.ORIGIN;
    private volatile BlockPos merchantAt = BlockPos.ORIGIN;

    private void heroGone(IntegratedServer s, WorldServer w, EntityPlayerMP p) {
        net.minecraft.util.math.AxisAlignedBB box = new net.minecraft.util.math.AxisAlignedBB(heroSpot).grow(8);
        boolean gone = w.getEntitiesWithinAABB(ru.death.chaosshard.hero.EntityHero.class, box, e -> !e.isDead).isEmpty();
        boolean blade = !w.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class, box,
                e -> e.getItem().getItem() == ModItems.KAEL_BLADE).isEmpty();
        for (net.minecraft.entity.item.EntityItem e : w.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class, box.grow(16))) {
            String it = e.getItem().getItem().getRegistryName() + " " + (int) e.posX + " " + (int) e.posY + " " + (int) e.posZ;
            mc.addScheduledTask(() -> line("  рядом лежит: " + it));
        }
        mc.addScheduledTask(() -> {
            check(gone, "Светоч растаял");
            check(blade, "клинок Каэля выпал, когда он растаял");
        });
    }

    private void turnBack(IntegratedServer s, WorldServer w, EntityPlayerMP p) {
        p.connection.setPlayerLocation(origin.getX() + 0.5, origin.getY() + 2, origin.getZ() - 8.5, 180F, 10F);
    }

    private void clearEntities() {
        for (Entity e : shown) {
            e.setDead();
        }
        shown.clear();
    }

    /** Модели, отрисовщики, названия — без мира. */
    private void assets() {
        IBakedModel missing = mc.getRenderItem().getItemModelMesher().getModelManager().getMissingModel();
        List<String> noItemModel = new ArrayList<>(), noName = new ArrayList<>();
        int items = 0;
        for (Item it : ForgeRegistries.ITEMS) {
            if (it.getRegistryName() == null || !Tags.MOD_ID.equals(it.getRegistryName().getNamespace())) {
                continue;
            }
            NonNullList<ItemStack> subs = NonNullList.create();
            if (it.getCreativeTab() != null) {
                it.getSubItems(it.getCreativeTab(), subs);
            }
            if (subs.isEmpty()) {
                subs.add(new ItemStack(it));
            }
            for (ItemStack st : subs) {
                items++;
                IBakedModel m = mc.getRenderItem().getItemModelWithOverrides(st, null, null);
                if (m == missing) {
                    noItemModel.add(it.getRegistryName() + "@" + st.getMetadata());
                }
                String n = st.getDisplayName();
                if (n.startsWith("item.") || n.startsWith("tile.") || n.contains(Tags.MOD_ID + ".")) {
                    noName.add(it.getRegistryName() + "@" + st.getMetadata() + " = " + n);
                }
            }
        }
        check(noItemModel.isEmpty(), "модели предметов: " + items + (noItemModel.isEmpty() ? "" : ", без модели: " + noItemModel));
        check(noName.isEmpty(), "названия предметов" + (noName.isEmpty() ? "" : ", без перевода: " + noName));
        List<String> noBlockModel = new ArrayList<>();
        int states = 0;
        for (Block b : ForgeRegistries.BLOCKS) {
            if (b.getRegistryName() == null || !Tags.MOD_ID.equals(b.getRegistryName().getNamespace())) {
                continue;
            }
            for (IBlockState st : b.getBlockState().getValidStates()) {
                if (st.getRenderType() != EnumBlockRenderType.MODEL) {
                    continue;
                }
                states++;
                if (mc.getBlockRendererDispatcher().getModelForState(st) == missing) {
                    noBlockModel.add(st.toString());
                }
            }
        }
        check(noBlockModel.isEmpty(), "модели блоков: " + states + " состояний" + (noBlockModel.isEmpty() ? "" : ", без модели: "
                + (noBlockModel.size() > 30 ? noBlockModel.subList(0, 30) + " … всего " + noBlockModel.size() : noBlockModel)));
        List<String> noRender = new ArrayList<>(), noEntName = new ArrayList<>();
        for (EntityEntry ee : ForgeRegistries.ENTITIES) {
            if (ee.getRegistryName() == null || !Tags.MOD_ID.equals(ee.getRegistryName().getNamespace())) {
                continue;
            }
            if (mc.getRenderManager().getEntityClassRenderObject(ee.getEntityClass()) == null) {
                noRender.add(ee.getRegistryName().toString());
            }
            if (EntityLiving.class.isAssignableFrom(ee.getEntityClass()) && !I18n.hasKey("entity." + ee.getName() + ".name")) {
                noEntName.add(ee.getName());
            }
        }
        // строки перевода, которые ломает String.format (одиночный %): на экране вышло бы «Format error»
        List<String> broken = new ArrayList<>();
        try (java.io.BufferedReader rd = new java.io.BufferedReader(new java.io.InputStreamReader(mc.getResourceManager()
                .getResource(new ResourceLocation(Tags.MOD_ID, "lang/" + mc.gameSettings.language.toLowerCase() + ".lang")).getInputStream(), StandardCharsets.UTF_8))) {
            String l;
            while ((l = rd.readLine()) != null) {
                int eq = l.indexOf('=');
                if (eq > 0 && !l.startsWith("#") && l.indexOf('%') >= 0) {
                    String k = l.substring(0, eq);
                    // эти три выводятся как есть (translateToLocal) — одиночный % там правилен
                    boolean raw = k.equals("chaosshard.challenge.hint") || k.equals("item.chaosshard.velmor_staff.desc")
                            || k.equals("item.chaosshard.lian_lute.desc");
                    if (!raw && I18n.format(k, "1", "2", "3", "4", "5", "6", "7", "8", "9", "10").startsWith("Format error")) {
                        broken.add(k);
                    }
                }
            }
        } catch (Exception ex) {
            broken.add("не прочитать перевод " + mc.gameSettings.language + ": " + ex);
        }
        check(broken.isEmpty(), "строки с % форматируются (" + mc.gameSettings.language + ")" + (broken.isEmpty() ? "" : ", ломаются: " + broken));
        check(noRender.isEmpty(), "отрисовщики существ" + (noRender.isEmpty() ? "" : ", нет у: " + noRender));
        check(noEntName.isEmpty(), "названия существ" + (noEntName.isEmpty() ? "" : ", нет у: " + noEntName));
    }

    private void finish() {
        line("");
        line("Итого: пройдено " + pass + ", провалено " + fail);
        try (Writer wr = new OutputStreamWriter(new FileOutputStream(new File(mc.gameDir, "chaosshard-clienttest.txt")), StandardCharsets.UTF_8)) {
            for (String s : out) {
                wr.write(s);
                wr.write('\n');
            }
        } catch (Exception ex) {
            ChaosShard.LOG.error("[clienttest] отчёт", ex);
        }
        ChaosShard.LOG.info("CLIENTTEST DONE pass={} fail={}", pass, fail);
        if (mc.world != null) {
            mc.world.sendQuittingDisconnectingPacket();
            mc.loadWorld(null);
        }
        mc.shutdown();
    }
}
