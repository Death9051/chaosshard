package ru.death.chaosshard.core.client;

import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import org.lwjgl.input.Keyboard;
import ru.death.chaosshard.client.ChaosUi;
import ru.death.chaosshard.core.ContainerCarrierBeetle;
import ru.death.chaosshard.core.TileCarrierBeetle;
import ru.death.chaosshard.network.ChaosNetwork;
import ru.death.chaosshard.network.PacketBeetleConfig;

import java.util.ArrayList;
import java.util.List;

/** Окно Жука-переносчика: режим («отдаёт» / «принимает»), имя канала, фильтр-образцы, сумка. */
public class GuiCarrierBeetle extends GuiContainer {

    private static final int W = 176, H = 180, CUT = 6;
    private static final int BG = 0xF0120D1A, HEAD = 0xF01A1326, LINE = 0xFF6E4FA0, LINE_LOW = 0x606E4FA0;
    private static final int MODE_Y = 22, CH_Y = 44;

    private final ContainerCarrierBeetle container;
    private GuiTextField channel;
    private boolean receive;
    private String sent;

    public GuiCarrierBeetle(ContainerCarrierBeetle c) {
        super(c);
        container = c;
        xSize = W;
        ySize = H;
        receive = c.tile.receives();
        sent = c.tile.channel();
    }

    @Override
    public void initGui() {
        super.initGui();
        Keyboard.enableRepeatEvents(true);
        channel = new GuiTextField(0, fontRenderer, guiLeft + 52, guiTop + CH_Y, W - 60, 12);
        channel.setMaxStringLength(TileCarrierBeetle.CHANNEL_MAX);
        channel.setText(sent);
        channel.setEnableBackgroundDrawing(true);
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        Keyboard.enableRepeatEvents(false);
        push();
    }

    private void push() {
        String c = channel.getText().trim();
        if (c.isEmpty()) {
            c = "1";
        }
        if (receive != container.tile.receives() || !c.equals(sent)) {
            sent = c;
            ChaosNetwork.CHANNEL.sendToServer(new PacketBeetleConfig(container.tile.getPos(), receive, c));
        }
    }

    private void chamfer(int x, int y, int w, int h, int cut, int color) {
        for (int i = 0; i < cut; i++) {
            drawRect(x + cut - i, y + i, x + w - cut + i, y + i + 1, color);
            drawRect(x + cut - i, y + h - 1 - i, x + w - cut + i, y + h - i, color);
        }
        drawRect(x, y + cut, x + w, y + h - cut, color);
    }

    private void frame(int x, int y, int w, int h, int cut, int color) {
        drawRect(x + cut, y, x + w - cut, y + 1, color);
        drawRect(x + cut, y + h - 1, x + w - cut, y + h, color);
        drawRect(x, y + cut, x + 1, y + h - cut, color);
        drawRect(x + w - 1, y + cut, x + w, y + h - cut, color);
        for (int i = 1; i < cut; i++) {
            drawRect(x + cut - i, y + i, x + cut - i + 1, y + i + 1, color);
            drawRect(x + w - cut + i - 1, y + i, x + w - cut + i, y + i + 1, color);
            drawRect(x + cut - i, y + h - 1 - i, x + cut - i + 1, y + h - i, color);
            drawRect(x + w - cut + i - 1, y + h - 1 - i, x + w - cut + i, y + h - i, color);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        GlStateManager.disableLighting();
        channel.drawTextBox();
        renderHoveredToolTip(mouseX, mouseY);
        List<String> tip = tip(mouseX - guiLeft, mouseY - guiTop);
        if (tip != null) {
            drawHoveringText(tip, mouseX, mouseY);
        }
    }

    private List<String> tip(int mx, int my) {
        List<String> out = new ArrayList<>();
        if (ChaosUi.in(mx, my, 8, MODE_Y, 78, 16)) {
            out.addAll(fontRenderer.listFormattedStringToWidth(I18n.format("chaosshard.beetle.gui.send.desc"), 200));
        } else if (ChaosUi.in(mx, my, 90, MODE_Y, 78, 16)) {
            out.addAll(fontRenderer.listFormattedStringToWidth(I18n.format("chaosshard.beetle.gui.receive.desc"), 200));
        } else if (ChaosUi.in(mx, my, 8, CH_Y - 2, W - 16, 16)) {
            out.addAll(fontRenderer.listFormattedStringToWidth(I18n.format("chaosshard.beetle.gui.channel.desc"), 200));
        } else {
            return null;
        }
        return out;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        int x = guiLeft, y = guiTop;
        GlStateManager.color(1, 1, 1, 1);
        frame(x - 1, y - 1, W + 2, H + 2, CUT + 1, 0x306E4FA0);
        chamfer(x, y, W, H, CUT, BG);
        drawRect(x + CUT, y + 1, x + W - CUT, y + 17, HEAD);
        frame(x, y, W, H, CUT, LINE);
        drawRect(x + 8, y + 17, x + W - 8, y + 18, LINE_LOW);
        int mx = mouseX - x, my = mouseY - y;
        ChaosUi.button(fontRenderer, x + 8, y + MODE_Y, 78, I18n.format("chaosshard.beetle.gui.send"),
                !receive ? 1 : ChaosUi.in(mx, my, 8, MODE_Y, 78, 16) ? 1 : 0, ChaosUi.OFF);
        ChaosUi.button(fontRenderer, x + 90, y + MODE_Y, 78, I18n.format("chaosshard.beetle.gui.receive"),
                receive ? 1 : ChaosUi.in(mx, my, 90, MODE_Y, 78, 16) ? 1 : 0, ChaosUi.OFF);
        // отметка выбранного режима — не только цветом
        int sx = receive ? x + 90 : x + 8;
        drawRect(sx + 3, y + MODE_Y + 13, sx + 75, y + MODE_Y + 14, 0xFFD9B8FF);
        for (int i = 0; i < TileCarrierBeetle.FILTER; i++) {
            ChaosUi.slot(x + ContainerCarrierBeetle.FX - 1 + i * 18, y + ContainerCarrierBeetle.FY - 1, ChaosUi.SLOT_OPEN);
        }
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 9; c++) {
                int sy = r < 3 ? ContainerCarrierBeetle.PY + r * 18 : ContainerCarrierBeetle.PY + 58;
                ChaosUi.slot(x + ContainerCarrierBeetle.PX - 1 + c * 18, y + sy - 1, ChaosUi.SLOT_OPEN);
            }
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawString(I18n.format("tile.chaosshard.carrier_beetle.name"), 8, 5, ChaosUi.TEXT);
        String moved = I18n.format("chaosshard.beetle.gui.moved", container.tile.moved());
        fontRenderer.drawString(moved, W - 8 - fontRenderer.getStringWidth(moved), 5, ChaosUi.SOFT);
        fontRenderer.drawString(I18n.format("chaosshard.beetle.gui.channel"), 8, CH_Y + 2, ChaosUi.SOFT);
        boolean empty = true;
        for (int i = 0; i < TileCarrierBeetle.FILTER; i++) {
            empty &= container.tile.filter.getStackInSlot(i).isEmpty();
        }
        fontRenderer.drawString(I18n.format(empty ? "chaosshard.beetle.gui.filter.all" : "chaosshard.beetle.gui.filter"), 8,
                ContainerCarrierBeetle.FY - 10, ChaosUi.DIM);
        fontRenderer.drawString(I18n.format("container.inventory"), ContainerCarrierBeetle.PX, ContainerCarrierBeetle.PY - 10, ChaosUi.SOFT);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws java.io.IOException {
        channel.mouseClicked(mouseX, mouseY, button);
        int mx = mouseX - guiLeft, my = mouseY - guiTop;
        if (button == 0 && ChaosUi.in(mx, my, 8, MODE_Y, 78, 16)) {
            receive = false;
            push();
            mc.player.playSound(net.minecraft.init.SoundEvents.UI_BUTTON_CLICK, 0.5F, 1.0F);
            return;
        }
        if (button == 0 && ChaosUi.in(mx, my, 90, MODE_Y, 78, 16)) {
            receive = true;
            push();
            mc.player.playSound(net.minecraft.init.SoundEvents.UI_BUTTON_CLICK, 0.5F, 1.0F);
            return;
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void keyTyped(char c, int key) throws java.io.IOException {
        if (channel.isFocused()) {
            if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) {
                channel.setFocused(false);
                push();
                return;
            }
            if (key != Keyboard.KEY_ESCAPE) {
                channel.textboxKeyTyped(c, key);
                return;
            }
        }
        super.keyTyped(c, key);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        channel.updateCursorCounter();
    }
}
