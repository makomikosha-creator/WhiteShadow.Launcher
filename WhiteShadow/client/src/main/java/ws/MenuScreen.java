package ws;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class MenuScreen extends Screen {
    private static final int PW = 380, PH = 250;
    private static final String[] TABS = {"Modules", "Layout", "Crosshair"};
    private float anim;
    private int tab;
    private Module drag;
    private int dx, dy;

    public MenuScreen() { super(Text.literal("WhiteShadow")); }

    @Override public boolean shouldPause() { return false; }

    private static int c(int rgb, float a) { return (Math.max(5, (int) (a * 255)) << 24) | (rgb & 0xFFFFFF); }
    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }
    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
    private int px() { return (width - PW) / 2; }
    private int py() { return (height - PH) / 2; }

    @Override
    public void render(DrawContext g, int mx, int my, float d) {
        anim = Modules.ANIM.enabled ? Math.min(1f, anim + d * 0.1f) : 1f;
        float e = 1 - (1 - anim) * (1 - anim) * (1 - anim);
        boolean layout = tab == 1;
        g.fill(0, 0, width, height, c(0x000000, (layout ? 0.25f : 0.55f) * e));
        int px = px(), py = py() + (int) ((1 - e) * 16);

        if (!layout) {
            g.fill(px, py, px + PW, py + PH, c(0x0C0C10, 0.96f * e));
            g.drawBorder(px, py, PW, PH, c(0xA855F7, 0.8f * e));
        }
        Logo.mark(g, px + 12, py + 10, e);
        Logo.text(g, px + 44, py + 11, 1.5f, e);
        g.drawText(textRenderer, "PvP CLIENT  |  Minecraft 1.20.1", px + 44, py + 28, c(0x8A8A96, e), false);

        for (int i = 0; i < TABS.length; i++) {
            int x = px + 12 + i * 84, y = py + 50;
            boolean act = tab == i;
            g.fill(x, y, x + 80, y + 16, act ? c(0xA855F7, 0.9f * e) : c(0x1A1A22, 0.95f * e));
            g.drawCenteredTextWithShadow(textRenderer, TABS[i], x + 40, y + 4, c(0xFFFFFF, e));
        }

        int y0 = py + 80;
        if (tab == 0) modules(g, mx, my, px, y0, e);
        else if (tab == 1) {
            g.drawCenteredTextWithShadow(textRenderer, "Drag HUD elements with the mouse", width / 2, height - 20, c(0xFFFFFF, e));
            for (Module m : Modules.ALL)
                if (m.enabled && m.w > 0)
                    g.drawBorder(m.x - 1, m.y - 1, m.w + 2, m.h + 2, m == drag ? 0xFFFFFFFF : Hud.ACCENT);
        } else crosshair(g, mx, my, px, y0, e);
    }

    private void modules(DrawContext g, int mx, int my, int px, int y0, float e) {
        for (int i = 0; i < Modules.ALL.size(); i++) {
            Module m = Modules.ALL.get(i);
            int x = px + 12 + (i % 2) * 182, y = y0 + (i / 2) * 30;
            boolean hov = in(mx, my, x, y, 174, 26);
            g.fill(x, y, x + 174, y + 26, c(hov ? 0x20202A : 0x16161C, 0.95f * e));
            m.anim += ((m.enabled ? 1f : 0f) - m.anim) * 0.25f;
            g.fill(x, y, x + 2, y + 26, c(mix(0x3A3A44, 0xA855F7, m.anim), e));
            g.drawText(textRenderer, m.name, x + 8, y + 4, c(0xFFFFFF, e), false);
            g.drawText(textRenderer, m.desc, x + 8, y + 15, c(0x8A8A96, e), false);
            int tx = x + 174 - 34, ty = y + 8;
            g.fill(tx, ty, tx + 28, ty + 10, c(mix(0x3A3A44, 0xA855F7, m.anim), e));
            int kx = tx + 1 + (int) (m.anim * 18);
            g.fill(kx, ty + 1, kx + 8, ty + 9, c(0xFFFFFF, e));
        }
    }

    private void crosshair(DrawContext g, int mx, int my, int px, int y0, float e) {
        String[] names = {"Size", "Gap", "Thickness", "Color"};
        int[] vals = {Config.crossSize, Config.crossGap, Config.crossThick, Config.crossColor + 1};
        for (int r = 0; r < 4; r++) {
            int y = y0 + r * 28;
            g.fill(px + 12, y, px + 250, y + 22, c(0x16161C, 0.95f * e));
            g.drawText(textRenderer, names[r], px + 20, y + 7, c(0xFFFFFF, e), false);
            btn(g, px + 150, y + 3, "<", mx, my, e);
            g.drawCenteredTextWithShadow(textRenderer, String.valueOf(vals[r]), px + 188, y + 7, c(0xFFFFFF, e));
            btn(g, px + 222, y + 3, ">", mx, my, e);
        }
        g.fill(px + 262, y0, px + 368, y0 + 106, c(0x16161C, 0.95f * e));
        g.drawCenteredTextWithShadow(textRenderer, "Preview", px + 315, y0 + 6, c(0x8A8A96, e));
        Hud.drawCross(g, px + 315, y0 + 56);
    }

    private void btn(DrawContext g, int x, int y, String t, int mx, int my, float e) {
        g.fill(x, y, x + 16, y + 16, c(in(mx, my, x, y, 16, 16) ? 0xA855F7 : 0x2A2A34, e));
        g.drawCenteredTextWithShadow(textRenderer, t, x + 8, y + 4, c(0xFFFFFF, e));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        int px = px(), py = py();
        for (int i = 0; i < TABS.length; i++)
            if (in(mx, my, px + 12 + i * 84, py + 50, 80, 16)) { tab = i; return true; }
        int y0 = py + 80;
        if (tab == 0) {
            for (int i = 0; i < Modules.ALL.size(); i++)
                if (in(mx, my, px + 12 + (i % 2) * 182, y0 + (i / 2) * 30, 174, 26)) {
                    Modules.ALL.get(i).toggle(); return true;
                }
        } else if (tab == 1) {
            for (Module m : Modules.ALL)
                if (m.enabled && m.w > 0 && in(mx, my, m.x, m.y, m.w, m.h)) {
                    drag = m; dx = (int) mx - m.x; dy = (int) my - m.y; return true;
                }
        } else {
            for (int r = 0; r < 4; r++) {
                int y = y0 + r * 28 + 3;
                int dir = in(mx, my, px + 150, y, 16, 16) ? -1 : in(mx, my, px + 222, y, 16, 16) ? 1 : 0;
                if (dir == 0) continue;
                switch (r) {
                    case 0 -> Config.crossSize = Math.max(1, Math.min(15, Config.crossSize + dir));
                    case 1 -> Config.crossGap = Math.max(0, Math.min(10, Config.crossGap + dir));
                    case 2 -> Config.crossThick = Math.max(1, Math.min(3, Config.crossThick + dir));
                    default -> Config.crossColor = Math.floorMod(Config.crossColor + dir, Config.COLORS.length);
                }
                return true;
            }
        }
        return super.mouseClicked(mx, my, b);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int b, double ddx, double ddy) {
        if (drag != null) { drag.x = (int) mx - dx; drag.y = (int) my - dy; return true; }
        return super.mouseDragged(mx, my, b, ddx, ddy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int b) {
        if (drag != null) { drag = null; Config.save(); }
        return super.mouseReleased(mx, my, b);
    }

    @Override
    public boolean keyPressed(int key, int sc, int mod) {
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) { close(); return true; }
        return super.keyPressed(key, sc, mod);
    }

    @Override public void removed() { Config.save(); }
}
