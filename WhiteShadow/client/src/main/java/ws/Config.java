package ws;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class Config {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("whiteshadow.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final int[] COLORS = {0xFFFFFFFF, 0xFFA855F7, 0xFF55FF55, 0xFFFF5555};
    public static int crossSize = 5, crossGap = 3, crossThick = 1, crossColor = 1;

    private static class Data {
        Map<String, Boolean> on = new HashMap<>();
        Map<String, int[]> pos = new HashMap<>();
        int size = 5, gap = 3, thick = 1, color = 1;
    }

    public static void load() {
        try {
            if (!Files.exists(FILE)) { save(); return; }
            Data d = GSON.fromJson(Files.readString(FILE), Data.class);
            if (d == null) return;
            for (Module m : Modules.ALL) {
                Boolean b = d.on.get(m.name);
                if (b != null) { m.enabled = b; m.anim = b ? 1f : 0f; }
                int[] p = d.pos.get(m.name);
                if (p != null && p.length == 2) { m.x = p[0]; m.y = p[1]; }
            }
            crossSize = d.size; crossGap = d.gap; crossThick = d.thick;
            crossColor = Math.floorMod(d.color, COLORS.length);
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static void save() {
        try {
            Data d = new Data();
            for (Module m : Modules.ALL) { d.on.put(m.name, m.enabled); d.pos.put(m.name, new int[]{m.x, m.y}); }
            d.size = crossSize; d.gap = crossGap; d.thick = crossThick; d.color = crossColor;
            Files.writeString(FILE, GSON.toJson(d));
        } catch (Exception e) { e.printStackTrace(); }
    }
}
