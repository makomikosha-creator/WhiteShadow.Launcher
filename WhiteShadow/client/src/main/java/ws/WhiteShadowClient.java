package ws;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class WhiteShadowClient implements ClientModInitializer {
    private static KeyBinding menuKey;
    private boolean applied;

    @Override
    public void onInitializeClient() {
        Config.load();
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "WhiteShadow Menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "WhiteShadow"));
        HudRenderCallback.EVENT.register(Hud::render);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!applied && mc.options != null) { applied = true; Modules.applyAll(); }
            while (menuKey.wasPressed()) mc.setScreen(new MenuScreen());
            if (mc.currentScreen != null && mc.currentScreen.getClass() == TitleScreen.class)
                mc.setScreen(new MainMenuScreen());
        });
    }
}
