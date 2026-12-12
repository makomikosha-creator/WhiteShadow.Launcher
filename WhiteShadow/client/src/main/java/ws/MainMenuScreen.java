package ws;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

public class MainMenuScreen extends Screen {
    private static final String[] ITEMS = {"Singleplayer", "Multiplayer", "Options", "WhiteShadow Settings", "Quit"};
    private final float[] hov = new float[ITEMS.length];
    private final long t0 = System.nanoTime();

    public MainMenuScreen() { super(Text.literal("WhiteShadow")); }

    @Override public boolean shouldCloseOnEsc() { return false; }

    private int bx() { return width / 2 - 100; }
    private int by(int i) { return height / 2 - 10 + i * 28; }

    @Override
    public void render(DrawContext g, int mx, int my, float d) {
        float t = (System.nanoTime() - t0) / 1e9f;
        g.fillGradient(0, 0, width, height, 0xFF050507, 0xFF160A26);

        // Анимированные фиолетовые частицы
        for (int i = 0; i < 60; i++) {
            long seed = i * 7919L;
            float x = (seed * 37 % width) + (float) Math.sin(t * 0.4f + i) * 18f;
            float y = height - ((t * (8 + i % 7 * 3) + seed % height) % height);
            int s = 1 + i % 3 / 2;
            int a = 40 + (int) (40 * Math.sin(t + i));
            g.fill((int) x, (int) y, (int) x + s, (int) y + s, (Math.max(5, a) << 24) | (i % 4 == 0 ? 0xFFFFFF : 0xA855F7));
        }

        float scale = 4f;
        float lw = Logo.textWidth() * scale;
        Logo.mark(g, (int) (width / 2f - 11), height / 8, 1f);
        Logo.text(g, width / 2f - lw / 2f, height / 8f + 34, scale, 1f);
        g.drawCenteredTextWithShadow(textRenderer, "P V P   C L I E N T", width / 2, height / 8 + 76, 0xFF8A8A96);

        for (int i = 0; i < ITEMS.length; i++) {
            int x = bx(), y = by(i);
            boolean h = mx >= x && mx < x + 200 && my >= y && my < y + 22;
            hov[i] += ((h ? 1f : 0f) - hov[i]) * 0.2f;
            int a = 0x90 + (int) (hov[i] * 0x50);
            g.fill(x, y, x + 200, y + 22, (a << 24) | 0x14141A);
            g.fill(x, y, x + 2 + (int) (hov[i] * 6), y + 22, 0xFFA855F7);
            g.drawCenteredTextWithShadow(textRenderer, ITEMS[i], x + 100, y + 7, h ? 0xFFFFFFFF : 0xFFC8C8D0);
        }
        g.drawText(textRenderer, "WhiteShadow Client 1.0.0  |  Minecraft 1.20.1", 6, height - 12, 0xFF6A6A76, false);
        g.drawText(textRenderer, "Fabric", width - 6 - textRenderer.getWidth("Fabric"), height - 12, 0xFF6A6A76, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        for (int i = 0; i < ITEMS.length; i++) {
            if (mx >= bx() && mx < bx() + 200 && my >= by(i) && my < by(i) + 22) {
                switch (i) {
                    case 0 -> client.setScreen(new SelectWorldScreen(this));
                    case 1 -> client.setScreen(new MultiplayerScreen(this));
                    case 2 -> client.setScreen(new OptionsScreen(this, client.options));
                    case 3 -> client.setScreen(new MenuScreen());
                    default -> client.scheduleStop();
                }
                return true;
            }
        }
        return super.mouseClicked(mx, my, b);
    }
}
