package com.dexter.client.hud;

import com.dexter.client.gui.ClickGuiScreen;
import com.dexter.client.gui.Ui;
import com.dexter.client.module.Mod;
import com.dexter.client.module.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class Hud {
    private static double bps;
    private static double lastX;
    private static double lastZ;

    private Hud() {}

    public static void tick(MinecraftClient mc) {
        if (mc.player == null) return;
        double dx = mc.player.getX() - lastX;
        double dz = mc.player.getZ() - lastZ;
        bps = Math.sqrt(dx * dx + dz * dz) * 20.0;
        lastX = mc.player.getX();
        lastZ = mc.player.getZ();
    }

    public static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || mc.currentScreen instanceof ClickGuiScreen) return;
        Mod hud = Modules.get("HUD");
        if (hud == null || !hud.isEnabled()) return;

        int sw = c.getScaledWindowWidth();
        int sh = c.getScaledWindowHeight();

        if (hud.on("Watermark")) watermark(c, mc);
        if (hud.on("Cooldowns")) cooldowns(c, mc, 4, 26);
        if (hud.on("Hot Keys")) hotKeys(c, sw / 2 - 128, 4);
        if (hud.on("Inventory")) inventory(c, mc, sw / 2 + 4, 4);
        if (hud.on("Target HUD")) targetHud(c, mc, sw / 2 - 60, sh / 2 + 28);
        if (hud.on("Coordinates")) coordinates(c, mc, 4, sh - 62);
        if (hud.on("Module List")) moduleList(c, sw);
        if (hud.on("Notifications")) notifications(c, sw, sh);
    }

    // ------------------------------------------------------------ widgets

    private static void watermark(DrawContext c, MinecraftClient mc) {
        String name = mc.getSession().getUsername();
        String server = mc.isInSingleplayer() ? "Singleplayer"
                : (mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address : "Server");
        String fps = "FPS: " + mc.getCurrentFps();

        int pad = 8;
        int w = pad + Ui.width("Dexter") + 10 + Ui.width(name) + 10 + Ui.width(server) + 10 + Ui.width(fps) + pad;
        Ui.rrect(c, 4, 4, w, 16, 6, Ui.PANEL);
        int x = 4 + pad;
        Ui.text(c, "Dexter", x, 8, Ui.ACCENT);
        x += Ui.width("Dexter") + 10;
        Ui.text(c, name, x, 8, Ui.WHITE);
        x += Ui.width(name) + 10;
        Ui.text(c, server, x, 8, Ui.TEXT);
        x += Ui.width(server) + 10;
        Ui.text(c, fps, x, 8, Ui.TEXT);
    }

    private static void cooldowns(DrawContext c, MinecraftClient mc, int x, int y) {
        var p = mc.player;
        int w = 120;
        Ui.rrect(c, x, y, w, 36, 6, Ui.PANEL);
        Ui.text(c, "Cooldowns", x + 8, y + 5, Ui.WHITE);

        float prog = Math.max(0f, Math.min(1f, p.getAttackCooldownProgress(0f)));
        Ui.text(c, "Attack", x + 8, y + 18, Ui.GRAY);
        int bx = x + 48;
        int bw = w - 56;
        c.fill(bx, y + 21, bx + bw, y + 24, 0x40FFFFFF);
        c.fill(bx, y + 21, bx + (int) (bw * prog), y + 24, Ui.ACCENT);

        int totems = p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING) ? p.getOffHandStack().getCount() : 0;
        for (int i = 0; i < 36; i++) {
            ItemStack s = p.getInventory().getStack(i);
            if (s.isOf(Items.TOTEM_OF_UNDYING)) totems += s.getCount();
        }
        Ui.text(c, "Totems: " + totems, x + 8, y + 27, totems > 0 ? Ui.TEXT : Ui.GRAY);
    }

    private static void hotKeys(DrawContext c, int x, int y) {
        List<Mod> bound = new ArrayList<>();
        for (Mod m : Modules.all()) if (m.key() > 0) bound.add(m);
        int h = 22 + (bound.size() + 1) * 11;
        Ui.rrect(c, x, y, 124, h, 6, Ui.PANEL);
        Ui.text(c, "Hot Keys", x + 8, y + 6, Ui.WHITE);
        int yy = y + 20;
        Ui.text(c, "ClickGui", x + 8, yy, Ui.TEXT);
        Ui.text(c, "[R-SHIFT]", x + 116 - Ui.width("[R-SHIFT]"), yy, Ui.ACCENT);
        yy += 11;
        for (Mod m : bound) {
            Ui.text(c, m.name(), x + 8, yy, m.isEnabled() ? Ui.ACCENT : Ui.TEXT);
            String k = "[" + keyName(m.key()) + "]";
            Ui.text(c, k, x + 116 - Ui.width(k), yy, Ui.GRAY);
            yy += 11;
        }
    }

    private static void inventory(DrawContext c, MinecraftClient mc, int x, int y) {
        int w = 9 * 18 + 12;
        int h = 22 + 3 * 18 + 6;
        Ui.rrect(c, x, y, w, h, 6, Ui.PANEL);
        Ui.text(c, "Inventory", x + 8, y + 6, Ui.WHITE);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int sx = x + 6 + col * 18;
                int sy = y + 20 + row * 18;
                c.fill(sx, sy, sx + 17, sy + 17, 0x30FFFFFF);
                ItemStack st = mc.player.getInventory().getStack(9 + row * 9 + col);
                if (!st.isEmpty()) {
                    c.drawItem(st, sx + 1, sy + 1);
                    c.drawStackOverlay(mc.textRenderer, st, sx + 1, sy + 1);
                }
            }
        }
    }

    private static void targetHud(DrawContext c, MinecraftClient mc, int x, int y) {
        LivingEntity t = Modules.KillAura.target;
        if (t == null && mc.targetedEntity instanceof LivingEntity le) t = le;
        if (t == null) t = mc.player;

        String name = t.getName().getString();
        float hp = t.getHealth();
        float max = Math.max(1f, t.getMaxHealth());
        float frac = Math.max(0f, Math.min(1f, hp / max));

        int w = 120;
        Ui.rrect(c, x, y, w, 34, 6, Ui.PANEL);
        Ui.rrect(c, x + 5, y + 5, 24, 24, 4, Ui.alpha(Ui.ACCENT, 200));
        String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT);
        Ui.text(c, initial, x + 5 + (24 - Ui.width(initial)) / 2, y + 13, Ui.WHITE);
        Ui.text(c, name, x + 35, y + 6, Ui.WHITE);
        Ui.text(c, "HP: " + (int) Math.ceil(hp), x + 35, y + 16, Ui.GRAY);
        int bx = x + 35;
        int bw = w - 42;
        c.fill(bx, y + 27, bx + bw, y + 30, 0x40FFFFFF);
        c.fill(bx, y + 27, bx + (int) (bw * frac), y + 30, Ui.ACCENT);
    }

    private static void coordinates(DrawContext c, MinecraftClient mc, int x, int y) {
        String s = String.format(Locale.US, "Xyz: %d, %d, %d  \u2022  Bps: %.1f",
                (int) mc.player.getX(), (int) mc.player.getY(), (int) mc.player.getZ(), bps);
        Ui.rrect(c, x, y, Ui.width(s) + 14, 16, 6, Ui.PANEL);
        Ui.text(c, s, x + 7, y + 4, Ui.TEXT);
    }

    private static void moduleList(DrawContext c, int sw) {
        List<Mod> active = new ArrayList<>();
        for (Mod m : Modules.all()) if (m.isEnabled() && !m.name().equals("HUD")) active.add(m);
        active.sort(Comparator.comparingInt((Mod m) -> -Ui.width(m.name())));
        int y = 4;
        for (Mod m : active) {
            int w = Ui.width(m.name()) + 12;
            int x = sw - w - 4;
            Ui.rrect(c, x, y, w, 14, 5, Ui.PANEL);
            Ui.rrect(c, sw - 6, y + 3, 2, 8, 1, Ui.ACCENT);
            Ui.text(c, m.name(), x + 5, y + 3, Ui.WHITE);
            y += 16;
        }
    }

    private static void notifications(DrawContext c, int sw, int sh) {
        long now = System.currentTimeMillis();
        int y = sh - 62;
        List<Notifications.Entry> list = Notifications.active();
        for (int i = list.size() - 1; i >= 0; i--) {
            Notifications.Entry e = list.get(i);
            long age = now - e.createdAt();
            int fade = age > Notifications.LIFETIME_MS - 400 ? (int) ((Notifications.LIFETIME_MS - age) * 255 / 400) : 255;
            int w = Ui.width(e.text()) + 26;
            int x = (sw - w) / 2;
            Ui.rrect(c, x, y, w, 18, 6, Ui.alpha(0x0B0B0D, Math.min(220, fade)));
            Ui.rrect(c, x + 6, y + 5, 3, 8, 1, Ui.alpha(Ui.ACCENT, fade));
            Ui.text(c, e.text(), x + 14, y + 5, Ui.alpha(Ui.WHITE, fade));
            y -= 20;
        }
    }

    private static String keyName(int key) {
        if (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) return String.valueOf((char) ('A' + (key - GLFW.GLFW_KEY_A)));
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) return "R-SHIFT";
        return "KEY" + key;
    }
}
