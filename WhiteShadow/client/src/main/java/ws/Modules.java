package ws;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.client.option.ParticlesMode;

import java.util.ArrayList;
import java.util.List;

public final class Modules {
    public static final List<Module> ALL = new ArrayList<>();

    public static final Module FPS       = add("FPS Counter", "Show current FPS", true, 6, 6);
    public static final Module CPS       = add("CPS Counter", "Clicks per second", true, 6, 26);
    public static final Module KEYS      = add("Keystrokes", "WASD + mouse buttons", true, 6, 48);
    public static final Module ARMOR     = add("Armor Status", "Armor and durability", true, 6, 112);
    public static final Module POTION    = add("Potion Status", "Active effects", true, 6, 190);
    public static final Module CROSSHAIR = add("Custom Crosshair", "Configurable crosshair", true, 0, 0);
    public static final Module VIGNETTE  = add("Shadow Vignette", "Purple screen glow", false, 0, 0);
    public static final Module PERF      = add("Performance Mode", "Fast graphics, no clouds", false, 0, 0);
    public static final Module PARTICLES = add("Low Particles", "Minimal particles", false, 0, 0);
    public static final Module ANIM      = add("UI Animations", "Smooth menu transitions", true, 0, 0);

    private static Module add(String n, String d, boolean e, int x, int y) {
        Module m = new Module(n, d, e, x, y);
        ALL.add(m);
        return m;
    }

    public static void applyAll() {
        if (PERF.enabled) applyPerf(true);
        if (PARTICLES.enabled) applyParticles(true);
    }

    public static void onToggle(Module m) {
        if (m == PERF) applyPerf(m.enabled);
        if (m == PARTICLES) applyParticles(m.enabled);
    }

    private static void applyPerf(boolean on) {
        GameOptions o = MinecraftClient.getInstance().options;
        if (o == null) return;
        o.getGraphicsMode().setValue(on ? GraphicsMode.FAST : GraphicsMode.FANCY);
        o.getCloudRenderMode().setValue(on ? CloudRenderMode.OFF : CloudRenderMode.FANCY);
        o.getEntityShadows().setValue(!on);
        o.getMaxFps().setValue(on ? 260 : 120);
        o.write();
    }

    private static void applyParticles(boolean on) {
        GameOptions o = MinecraftClient.getInstance().options;
        if (o == null) return;
        o.getParticles().setValue(on ? ParticlesMode.MINIMAL : ParticlesMode.ALL);
        o.write();
    }
}
