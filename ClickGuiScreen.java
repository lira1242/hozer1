package com.dexter.client.gui;

import com.dexter.client.module.Category;
import com.dexter.client.module.Mod;
import com.dexter.client.module.Modules;
import com.dexter.client.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Releon-style ClickGUI. Input is polled from GLFW so it does not depend on Screen input signatures. */
public final class ClickGuiScreen extends Screen0 {
    private static final int ROW = 16;
    private static final int SET_ROW = 15;
    private static final int HEADER = 24;
    private static final int GAP = 8;

    private final Set<Mod> expanded = new HashSet<>();
    private final boolean[] prevKey = new boolean[350];
    private boolean prevL;
    private boolean prevR;
    private boolean first = true;
    private Setting dragging;
    private String query = "";

    public ClickGuiScreen() {
        super(Text.literal("Dexter ClickGUI"));
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long win = mc.getWindow().getHandle();

        boolean l = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        boolean lEdge = l && !prevL && !first;
        boolean rEdge = r && !prevR && !first;
        prevL = l;
        prevR = r;
        if (!l) dragging = null;

        pollKeys(win);
        if (first) first = false;

        c.fill(0, 0, width, height, 0x70000000);

        Category[] cats = Category.values();
        int pw = Math.min(118, (width - 24 - GAP * (cats.length - 1)) / cats.length);
        int total = pw * cats.length + GAP * (cats.length - 1);
        int x0 = (width - total) / 2;
        int y0 = 24;

        for (int i = 0; i < cats.length; i++) {
            drawPanel(c, cats[i], x0 + i * (pw + GAP), y0, pw, mx, my, l, lEdge, rEdge);
        }

        // search bar
        int sw = 150;
        int sx = (width - sw) / 2;
        int sy = height - 30;
        Ui.rrect(c, sx, sy, sw, 18, 6, Ui.PANEL);
        String shown = query.isEmpty() ? "Search" : query + "_";
        Ui.text(c, shown, sx + 8, sy + 5, query.isEmpty() ? Ui.GRAY : Ui.WHITE);
    }

    private void drawPanel(DrawContext c, Category cat, int x, int y, int w,
                           int mx, int my, boolean l, boolean lEdge, boolean rEdge) {
        java.util.List<Mod> mods = new java.util.ArrayList<>();
        for (Mod m : Modules.of(cat)) {
            if (query.isEmpty() || m.name().toLowerCase(Locale.ROOT).contains(query)) mods.add(m);
        }

        int h = HEADER + 4;
        for (Mod m : mods) {
            h += ROW;
            if (expanded.contains(m)) h += m.settings().size() * SET_ROW;
        }
        h += 4;

        Ui.rrect(c, x, y, w, h, 8, Ui.PANEL);
        Ui.text(c, cat.title(), x + 10, y + 8, Ui.WHITE);
        c.fill(x + 10, y + HEADER - 2, x + w - 10, y + HEADER - 1, Ui.alpha(Ui.ACCENT, 160));

        int cy = y + HEADER + 4;
        for (Mod m : mods) {
            boolean hover = Ui.inside(mx, my, x + 4, cy, w - 8, ROW);
            if (hover) Ui.rrect(c, x + 4, cy, w - 8, ROW, 4, 0x26FFFFFF);
            if (m.isEnabled()) Ui.rrect(c, x + 4, cy + 3, 2, ROW - 6, 1, Ui.ACCENT);
            Ui.text(c, m.name(), x + 12, cy + 4, m.isEnabled() ? Ui.ACCENT : Ui.TEXT);
            if (!m.settings().isEmpty()) {
                Ui.text(c, expanded.contains(m) ? "-" : "...", x + w - 8 - Ui.width(expanded.contains(m) ? "-" : "..."),
                        cy + 4, Ui.GRAY);
            }
            if (hover && lEdge) Modules.toggle(m);
            if (hover && rEdge && !m.settings().isEmpty()) {
                if (!expanded.remove(m)) expanded.add(m);
            }
            cy += ROW;

            if (expanded.contains(m)) {
                for (Setting s : m.settings()) {
                    drawSetting(c, s, x + 8, cy, w - 16, mx, my, l, lEdge);
                    cy += SET_ROW;
                }
            }
        }
    }

    private void drawSetting(DrawContext c, Setting s, int x, int y, int w,
                             int mx, int my, boolean l, boolean lEdge) {
        boolean hover = Ui.inside(mx, my, x, y, w, SET_ROW);
        Ui.rrect(c, x, y, w, SET_ROW - 1, 3, hover ? 0x30FFFFFF : 0x18FFFFFF);
        Ui.text(c, s.name(), x + 5, y + 3, Ui.TEXT);

        if (s.isBool()) {
            String v = s.enabled() ? "ON" : "OFF";
            Ui.text(c, v, x + w - 5 - Ui.width(v), y + 3, s.enabled() ? Ui.ACCENT : Ui.GRAY);
            if (hover && lEdge) s.flip();
            return;
        }

        String v = String.format(Locale.US, "%.1f", s.number());
        Ui.text(c, v, x + w - 5 - Ui.width(v), y + 3, Ui.ACCENT);
        int bx = x + 3;
        int bw = w - 6;
        double frac = (s.number() - s.min()) / (s.max() - s.min());
        c.fill(bx, y + SET_ROW - 3, bx + bw, y + SET_ROW - 2, 0x40FFFFFF);
        c.fill(bx, y + SET_ROW - 3, bx + (int) (bw * frac), y + SET_ROW - 2, Ui.ACCENT);

        if (hover && lEdge) dragging = s;
        if (dragging == s && l) {
            double t = Math.max(0, Math.min(1, (mx - bx) / (double) bw));
            s.set(Math.round((s.min() + t * (s.max() - s.min())) * 10.0) / 10.0);
        }
    }

    private void pollKeys(long win) {
        for (int k = GLFW.GLFW_KEY_A; k <= GLFW.GLFW_KEY_Z; k++) {
            if (edge(win, k) && !first) query += (char) ('a' + (k - GLFW.GLFW_KEY_A));
        }
        if (edge(win, GLFW.GLFW_KEY_SPACE) && !first && !query.isEmpty()) query += " ";
        if (edge(win, GLFW.GLFW_KEY_BACKSPACE) && !first && !query.isEmpty()) {
            query = query.substring(0, query.length() - 1);
        }
        if (edge(win, GLFW.GLFW_KEY_RIGHT_SHIFT) && !first) close();
    }

    private boolean edge(long win, int key) {
        boolean down = GLFW.glfwGetKey(win, key) == GLFW.GLFW_PRESS;
        boolean was = prevKey[key];
        prevKey[key] = down;
        return down && !was;
    }
}
