package com.example.cheatmenu.core;

import java.util.ArrayList;
import java.util.List;

/**
 * The whole menu (layout, drawing, clicks, scrolling) in loader-independent code.
 * A loader's Screen only forwards render/click/scroll and implements Gfx.
 */
public final class MenuModel {
    public interface Gfx {
        void fill(int x1, int y1, int x2, int y2, int argb);
        void text(String s, int x, int y, int argb);
        int textWidth(String s);
        int width(); int height();
        void tooltip(String s, int x, int y);
    }

    private static final int COLS = 4, COL_W = 100, ROW_H = 13, SIDE_W = 130, TAB_H = 15, GAP = 6;
    private static final int GREEN = 0xFF2E7D4F, GREEN_HOVER = 0xFF3FA866;

    private final ModuleRegistry reg;
    private Category tab = Category.MOVEMENT;
    private CheatModule selected;
    private int x0, y0, totalW, gridY, sideX, settingsTop;

    public MenuModel(ModuleRegistry reg) { this.reg = reg; }

    private void layout(Gfx g) {
        totalW = COLS * COL_W + GAP + SIDE_W;
        x0 = Math.max(2, (g.width() - totalW) / 2);
        y0 = 22; gridY = y0 + TAB_H + 4;
        sideX = x0 + COLS * COL_W + GAP;
    }

    public void render(Gfx g, int mx, int my) {
        layout(g);
        g.fill(0, 0, g.width(), g.height(), 0x99000000);
        g.text("Cheat Menu  -  " + reg.all().size() + " modules", x0, 8, 0xFFFFFFFF);

        // tabs
        Category[] cats = Category.values();
        int tabW = totalW / cats.length;
        for (int i = 0; i < cats.length; i++) {
            int x = x0 + i * tabW;
            boolean active = cats[i] == tab, hover = mx >= x && mx < x + tabW && my >= y0 && my < y0 + TAB_H;
            g.fill(x, y0, x + tabW - 1, y0 + TAB_H, active ? GREEN : hover ? 0xFF333333 : 0xFF1E1E1E);
            String label = cats[i].label;
            while (label.length() > 1 && g.textWidth(label) > tabW - 4) label = label.substring(0, label.length() - 1);
            g.text(label, x + 3, y0 + 4, 0xFFFFFFFF);
        }

        // module grid
        List<CheatModule> mods = reg.byCategory(tab);
        int rows = (mods.size() + COLS - 1) / COLS;
        g.fill(x0, gridY, x0 + COLS * COL_W, gridY + Math.max(rows, 1) * ROW_H + 2, 0xCC111111);
        CheatModule hovered = null;
        for (int i = 0; i < mods.size(); i++) {
            CheatModule m = mods.get(i);
            int bx = x0 + (i % COLS) * COL_W, by = gridY + 1 + (i / COLS) * ROW_H;
            boolean over = mx >= bx && mx < bx + COL_W - 2 && my >= by && my < by + ROW_H - 1;
            if (over) hovered = m;
            int bg = m.isEnabled() ? (over ? GREEN_HOVER : GREEN) : (over ? 0xFF3A3A3A : 0xFF1E1E1E);
            g.fill(bx, by, bx + COL_W - 2, by + ROW_H - 1, bg);
            if (m == selected) { g.fill(bx, by, bx + 1, by + ROW_H - 1, 0xFFFFDD55); }
            String label = (m.isAction() ? "> " : "") + m.name;
            while (label.length() > 1 && g.textWidth(label) > COL_W - 8) label = label.substring(0, label.length() - 1);
            g.text(label, bx + 4, by + 3, m.isAction() ? 0xFFFFDD99 : m.isEnabled() ? 0xFFFFFFFF : 0xFFBBBBBB);
        }

        // side panel
        g.fill(sideX, gridY, sideX + SIDE_W, gridY + 150, 0xCC111111);
        int sy = gridY + 4;
        if (selected == null) {
            g.text("Right-click a module", sideX + 4, sy, 0xFF888888);
            g.text("for its settings.", sideX + 4, sy + 10, 0xFF888888);
            g.text("Left-click: toggle/run", sideX + 4, sy + 26, 0xFF888888);
            g.text("Scroll: change value", sideX + 4, sy + 36, 0xFF888888);
            g.text("Right Shift: close", sideX + 4, sy + 46, 0xFF888888);
            settingsTop = Integer.MAX_VALUE;
        } else {
            g.text(selected.name, sideX + 4, sy, 0xFFFFDD55); sy += 12;
            for (String line : wrap(g, selected.description, SIDE_W - 8)) { g.text(line, sideX + 4, sy, 0xFFAAAAAA); sy += 10; }
            if (!selected.source.equals("builtin")) { g.text("addon: " + selected.source, sideX + 4, sy, 0xFF77AAFF); sy += 10; }
            sy += 4; settingsTop = sy;
            if (selected.settings.isEmpty()) g.text("No settings", sideX + 4, sy, 0xFF888888);
            for (Setting s : selected.settings) {
                boolean over = mx >= sideX && mx < sideX + SIDE_W && my >= sy && my < sy + ROW_H;
                g.fill(sideX + 2, sy, sideX + SIDE_W - 2, sy + ROW_H - 1, over ? 0xFF3A3A3A : 0xFF1E1E1E);
                g.text(s.name, sideX + 6, sy + 3, 0xFFFFFFFF);
                String v = s.bool ? s.display() : "< " + s.display() + " >";
                g.text(v, sideX + SIDE_W - 6 - g.textWidth(v), sy + 3, 0xFFFFDD55);
                sy += ROW_H;
            }
        }

        g.text("Left-click toggle  |  Right-click settings  |  Scroll adjust  |  Right Shift close", x0, g.height() - 12, 0xFF888888);
        if (hovered != null && !hovered.description.isEmpty()) g.tooltip(hovered.description, mx, my);
    }

    private CheatModule moduleAt(int mx, int my) {
        List<CheatModule> mods = reg.byCategory(tab);
        for (int i = 0; i < mods.size(); i++) {
            int bx = x0 + (i % COLS) * COL_W, by = gridY + 1 + (i / COLS) * ROW_H;
            if (mx >= bx && mx < bx + COL_W - 2 && my >= by && my < by + ROW_H - 1) return mods.get(i);
        }
        return null;
    }

    private Setting settingAt(int mx, int my) {
        if (selected == null || mx < sideX || mx >= sideX + SIDE_W || my < settingsTop) return null;
        int idx = (my - settingsTop) / ROW_H;
        return idx >= 0 && idx < selected.settings.size() ? selected.settings.get(idx) : null;
    }

    public boolean click(int mx, int my, int button) {
        Category[] cats = Category.values();
        int tabW = totalW / cats.length;
        if (my >= y0 && my < y0 + TAB_H && mx >= x0 && mx < x0 + tabW * cats.length) {
            tab = cats[Math.min(cats.length - 1, (mx - x0) / tabW)]; selected = null; return true;
        }
        CheatModule m = moduleAt(mx, my);
        if (m != null) {
            if (button == 0) CheatMenu.toggle(m); else selected = m;
            return true;
        }
        Setting s = settingAt(mx, my);
        if (s != null) {
            if (s.bool) s.flip(); else s.adjust(mx < sideX + SIDE_W / 2 ? -1 : 1);
            CheatMenu.settingChanged(selected);
            return true;
        }
        return false;
    }

    public boolean scroll(int mx, int my, double amount) {
        int dir = amount > 0 ? 1 : -1;
        Setting s = settingAt(mx, my);
        CheatModule m = s != null ? selected : moduleAt(mx, my);
        if (s == null && m != null) for (Setting c : m.settings) if (!c.bool) { s = c; break; }
        if (s == null) return false;
        s.adjust(dir);
        CheatMenu.settingChanged(m);
        return true;
    }

    private static List<String> wrap(Gfx g, String text, int maxW) {
        List<String> lines = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String w : text.split(" ")) {
            String t = cur.length() == 0 ? w : cur + " " + w;
            if (g.textWidth(t) > maxW && cur.length() > 0) { lines.add(cur.toString()); cur = new StringBuilder(w); }
            else { cur = new StringBuilder(t); }
        }
        if (cur.length() > 0) lines.add(cur.toString());
        return lines;
    }
}
