package com.example.cheatmenu.fabric;

import com.example.cheatmenu.core.CheatMenu;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class CheatMenuFabric implements ClientModInitializer {
    public static KeyBinding openKey;

    @Override
    public void onInitializeClient() {
        CheatMenu.init(new FabricPlatform());

        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cheatmenu.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.cheatmenu"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.wasPressed()) {
                if (mc.player != null && mc.currentScreen == null) mc.setScreen(new CheatScreen());
            }
            CheatMenu.tick();
        });

        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()) return;
            int y = 4;
            for (String line : CheatMenu.hudLines()) { ctx.drawTextWithShadow(mc.textRenderer, line, 4, y, 0xFFFFFFFF); y += 10; }
            y = 4; int w = ctx.getScaledWindowWidth();
            for (String s : CheatMenu.activeList()) {
                ctx.drawTextWithShadow(mc.textRenderer, s, w - mc.textRenderer.getWidth(s) - 4, y, 0xFF55FF88); y += 10;
            }
        });
    }
}
