package com.vectorga.client;

import com.vectorga.network.ModNetwork;
import com.vectorga.network.TradeActionPacket;
import com.vectorga.network.TradeStatePacket;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Pantalla del comerciante: pestañas Comprar, Vender y Encargos. Todo se paga en cupones. */
public class TradeScreen extends Screen {
    private static final int W = 300;
    private static final int H = 214;
    private static final int ROW = 24;
    private static final int VISIBLE = 6;
    private enum Tab { COMPRAR, VENDER, ENCARGOS }

    private TradeStatePacket state;
    private Tab tab = Tab.COMPRAR;
    private int scroll;
    private int left;
    private int top;

    public TradeScreen(TradeStatePacket state) {
        super(Component.translatable("entity.vectorga.comerciante." + state.role()));
        this.state = state;
    }

    /** Abre la pantalla, o la actualiza si ya está abierta para el mismo comerciante. */
    public static void show(TradeStatePacket msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof TradeScreen s && s.state.outpostId() == msg.outpostId() && s.state.role().equals(msg.role())) {
            s.state = msg;
            s.rebuild();
        } else {
            mc.setScreen(new TradeScreen(msg));
        }
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        rebuild();
    }

    private List<TradeStatePacket.Row> rows() {
        return tab == Tab.COMPRAR ? state.sells() : tab == Tab.VENDER ? state.buys() : List.of();
    }

    private void rebuild() {
        clearWidgets();
        int tw = 90;
        addTab(Tab.COMPRAR, "vectorga.comercio.comprar", left + 8);
        addTab(Tab.VENDER, "vectorga.comercio.vender", left + 8 + tw + 6);
        addTab(Tab.ENCARGOS, "vectorga.comercio.encargos", left + 8 + (tw + 6) * 2);
        if (tab == Tab.ENCARGOS) {
            for (int i = 0; i < state.jobs().size(); i++) {
                TradeStatePacket.JobRow j = state.jobs().get(i);
                int action;
                String key;
                switch (j.state()) {
                    case "OFRECIDO" -> { action = TradeActionPacket.ACEPTAR; key = "vectorga.encargos.boton_aceptar"; }
                    case "ACEPTADO" -> { action = TradeActionPacket.ENTREGAR; key = "vectorga.encargos.boton_entregar"; }
                    case "CUMPLIDO" -> { action = TradeActionPacket.COBRAR; key = "vectorga.encargos.boton_cobrar"; }
                    default -> { action = -1; key = "vectorga.encargos.boton_cobrado"; }
                }
                int act = action;
                Button b = Button.builder(Component.translatable(key),
                        btn -> ModNetwork.CHANNEL.sendToServer(new TradeActionPacket(state.outpostId(), state.role(), act, j.slot())))
                        .bounds(left + W - 76, jobY(i) + 8, 66, 20).build();
                b.active = j.can() && action >= 0;
                addRenderableWidget(b);
            }
            return;
        }
        List<TradeStatePacket.Row> rows = rows();
        scroll = Math.max(0, Math.min(scroll, rows.size() - VISIBLE));
        for (int i = 0; i < Math.min(VISIBLE, rows.size() - scroll); i++) {
            TradeStatePacket.Row r = rows.get(scroll + i);
            boolean buy = tab == Tab.COMPRAR;
            Button b = Button.builder(Component.translatable(buy ? "vectorga.comercio.boton_comprar"
                            : "vectorga.comercio.boton_vender"),
                    btn -> ModNetwork.CHANNEL.sendToServer(new TradeActionPacket(state.outpostId(), state.role(),
                            buy ? TradeActionPacket.COMPRAR : TradeActionPacket.VENDER, r.index())))
                    .bounds(left + W - 76, rowY(i) + 2, 66, 20).build();
            b.active = r.can();
            addRenderableWidget(b);
        }
    }

    private void addTab(Tab t, String key, int x) {
        Button b = Button.builder(Component.translatable(key), btn -> {
            tab = t;
            scroll = 0;
            rebuild();
        }).bounds(x, top + 24, 90, 18).build();
        b.active = tab != t;
        addRenderableWidget(b);
    }

    private int jobY(int i) {
        return top + 52 + i * 46;
    }

    private int rowY(int i) {
        return top + 50 + i * ROW;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.fill(left, top, left + W, top + H, 0xE0201C18);
        g.renderOutline(left, top, W, H, 0xFF8A7A5A);
        g.drawString(font, title, left + 8, top + 8, 0xFFE8D8B0, false);
        Component coupons = Component.translatable("vectorga.comercio.cupones", state.coupons());
        g.drawString(font, coupons, left + W - 8 - font.width(coupons), top + 8, 0xFFE8D8B0, false);
        if (tab == Tab.ENCARGOS) {
            Component streak = Component.translatable("vectorga.encargos.racha", state.streak());
            g.drawString(font, streak, left + 8, top + H - 12, 0xFF908870, false);
            if (state.jobs().isEmpty()) {
                Component none = Component.translatable("vectorga.encargos.ninguno");
                g.drawString(font, none, left + (W - font.width(none)) / 2, top + 110, 0xFFB0A890, false);
            }
            for (int i = 0; i < state.jobs().size(); i++) {
                TradeStatePacket.JobRow j = state.jobs().get(i);
                int y = jobY(i);
                if (i % 2 == 0) {
                    g.fill(left + 4, y, left + W - 4, y + 44, 0x30FFFFFF);
                }
                List<net.minecraft.util.FormattedCharSequence> lines = font.split(j.text(), W - 96);
                for (int l = 0; l < Math.min(3, lines.size()); l++) {
                    g.drawString(font, lines.get(l), left + 8, y + 3 + l * 10, 0xFFFFFFFF, false);
                }
                Component reward = Component.translatable("vectorga.encargos.premio", j.reward(),
                        Component.translatable("vectorga.encargos.estado_" + j.state().toLowerCase()));
                g.drawString(font, reward, left + 8, y + 34, 0xFFC8C0A0, false);
            }
        } else {
            List<TradeStatePacket.Row> rows = rows();
            if (rows.isEmpty()) {
                Component none = Component.translatable("vectorga.comercio.nada");
                g.drawString(font, none, left + (W - font.width(none)) / 2, top + 110, 0xFFB0A890, false);
            }
            for (int i = 0; i < Math.min(VISIBLE, rows.size() - scroll); i++) {
                TradeStatePacket.Row r = rows.get(scroll + i);
                int y = rowY(i);
                if (i % 2 == 0) {
                    g.fill(left + 4, y, left + W - 4, y + ROW, 0x30FFFFFF);
                }
                ItemStack s = r.stack();
                g.renderItem(s, left + 8, y + 4);
                g.renderItemDecorations(font, s, left + 8, y + 4);
                String name = font.plainSubstrByWidth(s.getHoverName().getString(), 110);
                g.drawString(font, name, left + 30, y + 3, 0xFFFFFFFF, false);
                Component detail = Component.translatable(tab == Tab.COMPRAR ? "vectorga.comercio.fila_compra"
                        : "vectorga.comercio.fila_venta", r.price(), r.left());
                g.drawString(font, detail, left + 30, y + 13, r.left() > 0 ? 0xFFC8C0A0 : 0xFFB05050, false);
                if (mouseX >= left + 8 && mouseX < left + 24 && mouseY >= y + 4 && mouseY < y + 20) {
                    g.renderTooltip(font, s, mouseX, mouseY);
                }
            }
            if (rows.size() > VISIBLE) {
                Component more = Component.literal((scroll + 1) + "-" + Math.min(rows.size(), scroll + VISIBLE) + " / " + rows.size());
                g.drawString(font, more, left + 8, top + H - 12, 0xFF908870, false);
            }
        }
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int before = scroll;
        scroll = Math.max(0, Math.min(scroll - (int) Math.signum(delta), rows().size() - VISIBLE));
        if (scroll != before) {
            rebuild();
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
