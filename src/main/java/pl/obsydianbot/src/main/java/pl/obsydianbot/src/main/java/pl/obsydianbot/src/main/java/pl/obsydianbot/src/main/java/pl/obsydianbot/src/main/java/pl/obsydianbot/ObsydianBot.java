package pl.obsydianbot;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class ObsydianBot implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();
        Macro.init();

        KeyMapping open = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "ObsydianBot menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.categories.misc"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (open.consumeClick()) {
                if (mc.screen == null && mc.level != null) mc.setScreen(new MenuScreen());
            }
        });
    }
}
