package ws;

public class Module {
    public final String name, desc;
    public boolean enabled;
    public int x, y, w, h;
    public float anim;

    public Module(String name, String desc, boolean enabled, int x, int y) {
        this.name = name; this.desc = desc; this.enabled = enabled; this.x = x; this.y = y;
        this.anim = enabled ? 1f : 0f;
    }

    public void toggle() {
        enabled = !enabled;
        Modules.onToggle(this);
        Config.save();
    }
}
