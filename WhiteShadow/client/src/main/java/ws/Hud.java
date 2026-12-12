package ws;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.client.network.ClientPlayerEntity;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;

public final class Hud {
    public static final int ACCENT = 0xFFA855F7, BG = 0xA00C0C10;
    private static final Deque<Long> lmb = new ArrayDeque<>(), rmb = new ArrayDeque<>();
    private static boolean lPrev, rPrev;

    private static void poll(MinecraftClient mc) {
        long now = System.currentTimeMillis(), h = mc.getWindow().getHandle();
        boolean l = GLFW.glfwGetMouseButton(h, 0) == 1, r = GLFW.glfwGetMouseButton(h, 1) == 1;
        if (mc.currentScreen == null) {
            if (l && !lPrev) lmb.add(now);
            if (r && !rPrev) rmb.add(now);
        }
        lPrev = l; rPrev = r;
        while (!lmb.isEmpty() && now - lmb.peekFirst() > 1000) lmb.pollFirst();
        while (!rmb.isEmpty() && now - rmb.peekFirst() > 1000) rmb.pollFirst();
    }

    public static void render(DrawContext g, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        poll(mc);
        TextRenderer tr = mc.textRenderer;
        int sw = g.getScaledWindowWidth(), sh = g.getScaledWindowHeight();
        boolean editing = mc.currentScreen instanceof MenuScreen;

        if (Modules.VIGNETTE.enabled) {
            g.fillGradient(0, 0, sw, 40, 0x50A855F7, 0x00A855F7);
            g.fillGradient(0, sh - 40, sw, sh, 0x00A855F7, 0x50A855F7);
        }
        if (Modules.CROSSHAIR.enabled && mc.options.getPerspective().isFirstPerson())
            drawCross(g, sw / 2, sh / 2);

        if (Modules.FPS.enabled) {
            String s = mc.getCurrentFps() + " FPS";
            box(g, Modules.FPS, tr.getWidth(s) + 10, 14);
            g.drawText(tr, s, Modules.FPS.x + 6, Modules.FPS.y + 3, 0xFFFFFFFF, true);
        }
        if (Modules.CPS.enabled) {
            String s = lmb.size() + " | " + rmb.size() + " CPS";
            box(g, Modules.CPS, tr.getWidth(s) + 10, 14);
            g.drawText(tr, s, Modules.CPS.x + 6, Modules.CPS.y + 3, 0xFFFFFFFF, true);
        }
        if (Modules.KEYS.enabled) keys(g, tr, mc);
        if (Modules.ARMOR.enabled) armor(g, tr, mc.player);
        if (Modules.POTION.enabled) potions(g, tr, mc.player, editing);

        for (Module m : Modules.ALL) {
            if (m.w > 0) {
                m.x = Math.max(0, Math.min(sw - m.w, m.x));
                m.y = Math.max(0, Math.min(sh - m.h, m.y));
            }
        }
    }

    private static void box(DrawContext g, Module m, int w, int h) {
        m.w = w; m.h = h;
        g.fill(m.x, m.y, m.x + w, m.y + h, BG);
        g.fill(m.x, m.y, m.x + 2, m.y + h, ACCENT);
    }

    private static void key(DrawContext g, TextRenderer tr, int x, int y, int w, int h, String t, boolean on) {
        g.fill(x, y, x + w, y + h, on ? 0xC0A855F7 : BG);
        g.drawCenteredTextWithShadow(tr, t, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
    }

    private static void keys(DrawContext g, TextRenderer tr, MinecraftClient mc) {
        Module m = Modules.KEYS; m.w = 56; m.h = 54;
        int x = m.x, y = m.y;
        key(g, tr, x + 19, y, 18, 18, "W", mc.options.forwardKey.isPressed());
        key(g, tr, x, y + 19, 18, 18, "A", mc.options.leftKey.isPressed());
        key(g, tr, x + 19, y + 19, 18, 18, "S", mc.options.backKey.isPressed());
        key(g, tr, x + 38, y + 19, 18, 18, "D", mc.options.rightKey.isPressed());
        key(g, tr, x, y + 38, 28, 16, "L", lPrev);
        key(g, tr, x + 28, y + 38, 28, 16, "R", rPrev);
    }

    private static void armor(DrawContext g, TextRenderer tr, ClientPlayerEntity p) {
        Module m = Modules.ARMOR;
        box(g, m, 52, 72);
        for (int i = 0; i < 4; i++) {
            ItemStack s = p.getInventory().getArmorStack(3 - i);
            int y = m.y + 2 + i * 17;
            g.drawItem(s, m.x + 4, y);
            if (!s.isEmpty() && s.isDamageable())
                g.drawText(tr, String.valueOf(s.getMaxDamage() - s.getDamage()), m.x + 22, y + 4, 0xFFFFFFFF, true);
        }
    }

    private static void potions(DrawContext g, TextRenderer tr, ClientPlayerEntity p, boolean editing) {
        Module m = Modules.POTION;
        var effects = p.getStatusEffects();
        if (effects.isEmpty()) {
            if (editing) { box(g, m, 80, 14); g.drawText(tr, "Potion Status", m.x + 6, m.y + 3, 0xFF8A8A96, true); }
            else { m.w = 0; m.h = 0; }
            return;
        }
        int w = 90, y = m.y;
        for (StatusEffectInstance e : effects)
            w = Math.max(w, tr.getWidth(label(e)) + 10);
        m.w = w; m.h = effects.size() * 12 + 2;
        g.fill(m.x, m.y, m.x + w, m.y + m.h, BG);
        g.fill(m.x, m.y, m.x + 2, m.y + m.h, ACCENT);
        for (StatusEffectInstance e : effects) {
            g.drawText(tr, label(e), m.x + 6, y + 3, 0xFFFFFFFF, true);
            y += 12;
        }
    }

    private static String label(StatusEffectInstance e) {
        int sec = e.getDuration() / 20;
        return e.getEffectType().getName().getString() + " " + (e.getAmplifier() + 1)
                + " " + (sec / 60) + ":" + String.format("%02d", sec % 60);
    }

    public static void drawCross(DrawContext g, int cx, int cy) {
        int s = Config.crossSize, gap = Config.crossGap, t = Config.crossThick;
        int c = Config.COLORS[Config.crossColor];
        int a = t / 2, b = t - a;
        g.fill(cx - gap - s, cy - a, cx - gap, cy + b, c);
        g.fill(cx + gap, cy - a, cx + gap + s, cy + b, c);
        g.fill(cx - a, cy - gap - s, cx + b, cy - gap, c);
        g.fill(cx - a, cy + gap, cx + b, cy + gap + s, c);
    }
}
