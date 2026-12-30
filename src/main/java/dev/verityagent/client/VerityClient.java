package dev.verityagent.client;

import dev.verityagent.VerityMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class VerityClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(VerityMod.ENTITY, VerityRenderer::new);
        EntityRendererRegistry.register(VerityMod.BOX, BoxRenderer::new);

        BuiltinItemRendererRegistry.INSTANCE.register(VerityMod.ITEM,
                (stack, mode, matrices, consumers, light, overlay) -> {
                    matrices.push();
                    matrices.translate(0.5f, 0.5f, 0.5f);
                    VerityMesh.render(matrices, consumers, light, overlay, 0.9f, 0);
                    matrices.pop();
                });

        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.verity_agent.config",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.verity_agent"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.wasPressed()) client.setScreen(new VerityConfigScreen(client.currentScreen));
        });

        // "Verity Agent" button on the Options and pause screens
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof OptionsScreen || screen instanceof GameMenuScreen) {
                Screens.getButtons(screen).add(ButtonWidget.builder(Text.translatable("button.verity_agent.settings"),
                                b -> client.setScreen(new VerityConfigScreen(screen)))
                        .dimensions(5, 5, 100, 20).build());
            }
        });
    }
}
