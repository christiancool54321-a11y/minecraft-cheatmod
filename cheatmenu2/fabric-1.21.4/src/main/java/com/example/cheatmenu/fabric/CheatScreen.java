package com.example.cheatmenu.fabric;

import com.example.cheatmenu.core.CheatMenu;
import com.example.cheatmenu.core.MenuModel;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class CheatScreen extends Screen {
    public CheatScreen() { super(Text.literal("Cheat Menu")); }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        CheatMenu.menu.render(new MenuModel.Gfx() {
            public void fill(int x1, int y1, int x2, int y2, int argb) { ctx.fill(x1, y1, x2, y2, argb); }
            public void text(String s, int x, int y, int argb) { ctx.drawTextWithShadow(textRenderer, s, x, y, argb); }
            public int textWidth(String s) { return textRenderer.getWidth(s); }
            public int width() { return CheatScreen.this.width; }
            public int height() { return CheatScreen.this.height; }
            public void tooltip(String s, int x, int y) { ctx.drawTooltip(textRenderer, Text.literal(s), x, y); }
        }, mx, my);
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        return CheatMenu.menu.click((int) mx, (int) my, button) || super.mouseClicked(mx, my, button);
    }
    @Override public boolean mouseScrolled(double mx, double my, double h, double v) {
        return CheatMenu.menu.scroll((int) mx, (int) my, v) || super.mouseScrolled(mx, my, h, v);
    }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT || CheatMenuFabric.openKey.matchesKey(key, scan)) { close(); return true; }
        return super.keyPressed(key, scan, mods);
    }
    @Override public void close() { CheatMenu.saveConfig(); super.close(); }
}
