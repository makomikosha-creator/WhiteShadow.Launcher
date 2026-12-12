package ws;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

/** Собственный логотип WhiteShadow: белый блок "W" с фиолетовой тенью. */
public final class Logo {
    public static void mark(DrawContext g, int x, int y, float a) {
        int al = Math.max(5, (int) (a * 255)) << 24;
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        g.fill(x + 3, y + 3, x + 25, y + 25, al | 0x7C3AED);
        g.fill(x, y, x + 22, y + 22, al | 0xFFFFFF);
        MatrixStack ms = g.getMatrices();
        ms.push(); ms.translate(x + 5, y + 4, 0); ms.scale(1.6f, 1.6f, 1);
        g.drawText(tr, "W", 0, 0, al | 0x0C0C10, false);
        ms.pop();
    }

    public static void text(DrawContext g, float x, float y, float scale, float a) {
        int al = Math.max(5, (int) (a * 255)) << 24;
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        MatrixStack ms = g.getMatrices();
        ms.push(); ms.translate(x, y, 0); ms.scale(scale, scale, 1);
        g.drawText(tr, "WHITE", 0, 0, al | 0xFFFFFF, true);
        g.drawText(tr, "SHADOW", tr.getWidth("WHITE"), 0, al | 0xA855F7, true);
        ms.pop();
    }

    public static int textWidth() {
        return MinecraftClient.getInstance().textRenderer.getWidth("WHITESHADOW");
    }
}
