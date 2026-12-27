package com.vectorga.client;

import com.vectorga.network.OpenNotePacket;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Pantalla de papel viejo para leer una nota o un papelito. */
public final class NoteScreen extends Screen {
    private static final int W = 220;
    private static final int H = 236;
    private static final int LINE = 10;
    private static final int TEXT_TOP = 30;
    private static final int TEXT_BOTTOM = 44;
    private static final int PAPER = 0xFFE8DDC2;
    private static final int PAPER_EDGE = 0xFFB8A57E;
    private static final int YELLOW = 0xFFF3E08A;
    private static final int YELLOW_EDGE = 0xFFC9B24E;
    private static final int RULE = 0xFF9DB6CF;
    private static final int INK = 0xFF2E2418;
    private static final int FADED = 0xFF7A6A52;

    private final OpenNotePacket note;
    private final List<List<FormattedCharSequence>> pages = new ArrayList<>();
    private int page;
    private Button prev;
    private Button next;

    private NoteScreen(OpenNotePacket note) {
        super(Component.literal(note.title()));
        this.note = note;
    }

    public static void open(OpenNotePacket note) {
        Minecraft.getInstance().setScreen(new NoteScreen(note));
    }

    @Override
    protected void init() {
        pages.clear();
        int perPage = (H - TEXT_TOP - TEXT_BOTTOM) / LINE;
        List<FormattedCharSequence> lines = new ArrayList<>(font.split(Component.literal(note.text()), W - 28));
        if (note.papelito() && !note.title().isEmpty()) {
            lines.add(FormattedCharSequence.EMPTY);
            lines.add(Component.literal("— " + note.title()).getVisualOrderText());
        }
        for (int i = 0; i < lines.size(); i += perPage) {
            pages.add(lines.subList(i, Math.min(lines.size(), i + perPage)));
        }
        if (pages.isEmpty()) {
            pages.add(List.of());
        }
        page = Math.min(page, pages.size() - 1);
        int x = left();
        int y = top();
        prev = addRenderableWidget(Button.builder(Component.literal("<"), b -> turn(-1))
                .bounds(x + 8, y + H - 26, 20, 18).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"), b -> turn(1))
                .bounds(x + W - 28, y + H - 26, 20, 18).build());
        updateButtons();
    }

    private void turn(int by) {
        page = Math.max(0, Math.min(pages.size() - 1, page + by));
        updateButtons();
    }

    private void updateButtons() {
        prev.visible = pages.size() > 1 && page > 0;
        next.visible = pages.size() > 1 && page < pages.size() - 1;
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int x = left();
        int y = top();
        boolean yellow = note.papelito();
        g.fill(x - 1, y - 1, x + W + 1, y + H + 1, yellow ? YELLOW_EDGE : PAPER_EDGE);
        g.fill(x, y, x + W, y + H, yellow ? YELLOW : PAPER);
        if (yellow) {
            for (int ly = y + TEXT_TOP + LINE - 1; ly < y + H - TEXT_BOTTOM; ly += LINE) {
                g.fill(x + 6, ly, x + W - 6, ly + 1, RULE);
            }
        } else if (!note.title().isEmpty()) {
            g.drawString(font, Component.literal(note.title()).withStyle(ChatFormatting.BOLD), x + 14, y + 12, INK, false);
        }
        List<FormattedCharSequence> lines = pages.get(page);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), x + 14, y + TEXT_TOP + i * LINE, INK, false);
        }
        int footer = y + H - 38;
        if (!note.story().isEmpty()) {
            Component story = Component.translatable("vectorga.nota.historia", note.story(), note.part(), note.parts());
            g.drawString(font, story, x + 14, footer, FADED, false);
        }
        Component count = Component.translatable(yellow ? "vectorga.nota.papelitos" : "vectorga.nota.encontradas",
                note.found(), note.total());
        g.drawString(font, count, x + (W - font.width(count)) / 2, y + H - 21, FADED, false);
        if (pages.size() > 1) {
            String p = (page + 1) + "/" + pages.size();
            g.drawString(font, p, x + W - 14 - font.width(p), footer, FADED, false);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 262) { // flecha derecha
            turn(1);
            return true;
        }
        if (key == 263) { // flecha izquierda
            turn(-1);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
