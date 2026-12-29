package ru.paintmod;

import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.TextComponent;

public class PaintScreen extends Screen {
    /** Слои и история отмены, пока игра не закрыта. */
    private static class Canvas {
        List<int[]> layers = new ArrayList<>();
        Deque<List<int[]>> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
        int current = 0;
    }

    private static final Map<String, Canvas> CANVASES = new HashMap<>();
    private static final String[] TOOLS = {"Кисть", "Ластик", "Залить", "Пипетка"};
    private static final int[] PALETTE = {0x000000, 0xFFFFFF, 0x888888, 0xE03030, 0xF08020, 0xF0E030,
        0x30B030, 0x30C0C0, 0x3050E0, 0x9040C0, 0xF080B0, 0x805030};
    private static int tool = 0, size = 1, slot = 1;
    private static int[] rgba = {224, 48, 48, 255};

    private final TextureAtlasSprite sprite;
    private final int w, h;
    private final Canvas canvas;
    private int cell, left, top, panel;
    private String status = "";

    public PaintScreen(TextureAtlasSprite sprite) {
        super(new TextComponent("Paint"));
        this.sprite = sprite;
        w = sprite.getWidth();
        h = sprite.getHeight();
        String key = sprite.getName().toString() + w + "x" + h;
        Canvas c = CANVASES.get(key);
        if (c == null) {
            c = new Canvas();
            c.layers.add(Textures.original(sprite));
            CANVASES.put(key, c);
        }
        canvas = c;
    }

    private void button(int col, int row, int cols, String text, Runnable action) {
        int bw = 188 / cols;
        addButton(new Button(panel + col * bw, 4 + row * 21, bw - 2, 20, text, b -> {
            action.run();
            refresh();
        }));
    }

    private void refresh() {
        buttons.clear();
        children.clear();
        init();
    }

    @Override
    protected void init() {
        cell = Math.max(1, Math.min((width - 200) / w, (height - 30) / h));
        left = 6;
        top = 6;
        panel = width - 192;
        for (int i = 0; i < 4; i++) {
            final int t = i;
            button(i, 0, 4, (tool == i ? "§e" : "") + TOOLS[i], () -> tool = t);
        }
        button(0, 1, 2, "Толщина: " + size, () -> size = size % 4 + 1);
        button(1, 1, 4 / 2, "Слой " + (canvas.current + 1) + "/" + canvas.layers.size(),
            () -> canvas.current = (canvas.current + 1) % canvas.layers.size());
        button(0, 2, 3, "+ Слой", this::addLayer);
        button(1, 2, 3, "- Слой", this::removeLayer);
        button(2, 2, 3, (rgba[3] == 0 ? "§e" : "") + "Прозрач.", () -> {
            rgba[3] = rgba[3] == 0 ? 255 : 0;
            if (tool != 2) tool = 0;
        });
        button(0, 3, 2, "Отменить Ctrl+Z", () -> history(canvas.undo, canvas.redo));
        button(1, 3, 2, "Вернуть Ctrl+Y", () -> history(canvas.redo, canvas.undo));
        button(0, 4, 4, "<<", () -> slot = Math.max(1, slot - 10));
        button(1, 4, 4, "<", () -> slot = Math.max(1, slot - 1));
        button(2, 4, 4, ">", () -> slot = Math.min(99, slot + 1));
        button(3, 4, 4, ">>", () -> slot = Math.min(99, slot + 10));
        button(0, 5, 2, "Сохранить (" + slot + ")", () -> {
            Textures.save(slot, merged(), w, h);
            status = "Сохранено в " + slot;
        });
        button(1, 5, 2, "Загрузить (" + slot + ")", this::load);
        button(0, 6, 1, "Применить к этому виду блоков", () -> {
            Textures.applyOne(sprite, merged(), w, h);
            status = "Применено";
        });
        button(0, 7, 1, "Применить ко ВСЕМ блокам мира", () -> {
            Textures.applyAll(merged(), w, h);
            status = "Применено ко всем блокам";
        });
        button(0, 8, 1, "Сбросить все перекраски", () -> {
            Textures.resetAll();
            CANVASES.clear();
            onClose();
        });
    }

    private void snapshot() {
        canvas.undo.push(copy());
        if (canvas.undo.size() > 50) canvas.undo.removeLast();
        canvas.redo.clear();
    }

    private List<int[]> copy() {
        List<int[]> list = new ArrayList<>();
        for (int[] layer : canvas.layers) list.add(layer.clone());
        return list;
    }

    private void history(Deque<List<int[]>> from, Deque<List<int[]>> to) {
        if (from.isEmpty()) return;
        to.push(copy());
        canvas.layers = from.pop();
        canvas.current = Math.min(canvas.current, canvas.layers.size() - 1);
    }

    private void addLayer() {
        if (canvas.layers.size() >= 8) return;
        snapshot();
        canvas.layers.add(new int[w * h]);
        canvas.current = canvas.layers.size() - 1;
    }

    private void removeLayer() {
        if (canvas.layers.size() < 2) return;
        snapshot();
        canvas.layers.remove(canvas.current);
        canvas.current = Math.max(0, canvas.current - 1);
    }

    private void load() {
        BufferedImage img = Textures.read(Textures.slot(slot));
        if (img == null) {
            status = "Ячейка " + slot + " пустая";
            return;
        }
        snapshot();
        int[] layer = canvas.layers.get(canvas.current);
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++)
                layer[y * w + x] = img.getRGB(x * img.getWidth() / w, y * img.getHeight() / h);
        status = "Загружено из " + slot;
    }

    private static int blend(int below, int above) {
        float a = (above >>> 24) / 255f, b = (below >>> 24) / 255f * (1 - a), out = a + b;
        if (out == 0) return 0;
        int result = Math.round(out * 255) << 24;
        for (int s = 0; s <= 16; s += 8)
            result |= Math.round((((above >> s) & 255) * a + ((below >> s) & 255) * b) / out) << s;
        return result;
    }

    private int[] merged() {
        int[] px = new int[w * h];
        for (int[] layer : canvas.layers)
            for (int i = 0; i < px.length; i++) px[i] = blend(px[i], layer[i]);
        return px;
    }

    private int color() {
        return rgba[3] << 24 | rgba[0] << 16 | rgba[1] << 8 | rgba[2];
    }

    private void paint(int x, int y) {
        int[] layer = canvas.layers.get(canvas.current);
        for (int dy = 0; dy < size; dy++)
            for (int dx = 0; dx < size; dx++)
                if (x + dx < w && y + dy < h)
                    if (tool != 1 && rgba[3] == 0) clearPixel((y + dy) * w + x + dx);
                    else layer[(y + dy) * w + x + dx] = tool == 1 ? 0 : color();
    }

    private void clearPixel(int i) {
        for (int[] l : canvas.layers) l[i] = 0;
    }

    private void fillArea(int x, int y) {
        boolean hole = rgba[3] == 0;
        // Прозрачный цвет вырезает область насквозь, по всем слоям
        int[] layer = hole ? merged() : canvas.layers.get(canvas.current);
        int old = layer[y * w + x], now = hole ? 0 : color();
        if (old == now) return;
        Deque<Integer> queue = new ArrayDeque<>();
        queue.push(y * w + x);
        while (!queue.isEmpty()) {
            int i = queue.pop();
            if (layer[i] != old) continue;
            layer[i] = now;
            if (hole) clearPixel(i);
            if (i % w > 0) queue.push(i - 1);
            if (i % w < w - 1) queue.push(i + 1);
            if (i >= w) queue.push(i - w);
            if (i < w * (h - 1)) queue.push(i + w);
        }
    }

    private void pick(int c) {
        rgba = new int[] {(c >> 16) & 255, (c >> 8) & 255, c & 255, c >>> 24};
    }

    private boolean onCanvas(double mx, double my) {
        return mx >= left && my >= top && mx < left + w * cell && my < top + h * cell;
    }

    /** Ползунки R G B A и палитра под кнопками. */
    private boolean colorClick(double mx, double my) {
        int x = (int) mx - panel, y = (int) my - 195;
        if (x < 0 || x >= 188 || y < 0) return false;
        if (y < 32) {
            rgba[y / 8] = Math.max(0, Math.min(255, (x - 12) * 255 / 150));
            return true;
        }
        if (y >= 34 && y < 44 && x < PALETTE.length * 15) {
            pick(0xFF000000 | PALETTE[x / 15]);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        if (onCanvas(mx, my)) {
            int x = (int) (mx - left) / cell, y = (int) (my - top) / cell;
            if (tool == 3) {
                pick(merged()[y * w + x]);
                tool = 0;
                refresh();
            } else {
                snapshot();
                if (tool == 2) fillArea(x, y);
                else paint(x, y);
            }
            return true;
        }
        return colorClick(mx, my) || super.mouseClicked(mx, my, b);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int b, double dx, double dy) {
        if (tool < 2 && onCanvas(mx, my)) {
            paint((int) (mx - left) / cell, (int) (my - top) / cell);
            return true;
        }
        return colorClick(mx, my);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (hasControlDown() && (key == 90 || key == 89)) {
            if (key == 90) history(canvas.undo, canvas.redo);
            else history(canvas.redo, canvas.undo);
            refresh();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        renderBackground();
        int[] px = merged();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int sx = left + x * cell, sy = top + y * cell;
                fill(sx, sy, sx + cell, sy + cell, (x + y) % 2 == 0 ? 0xFFBBBBBB : 0xFF888888);
                fill(sx, sy, sx + cell, sy + cell, px[y * w + x]);
            }
        }
        String[] names = {"R", "G", "B", "A"};
        for (int i = 0; i < 4; i++) {
            int y = 195 + i * 8;
            drawString(font, names[i], panel, y, 0xFFFFFF);
            fill(panel + 12, y + 1, panel + 162, y + 7, 0xFF333333);
            fill(panel + 12, y + 1, panel + 12 + rgba[i] * 150 / 255, y + 7, 0xFFDDDDDD);
            drawString(font, String.valueOf(rgba[i]), panel + 166, y, 0xFFFFFF);
        }
        for (int i = 0; i < PALETTE.length; i++)
            fill(panel + i * 15, 229, panel + i * 15 + 13, 239, 0xFF000000 | PALETTE[i]);
        fill(panel - 14, 195, panel - 4, 205, color());
        drawString(font, status, left, height - 12, 0x80FF80);
        super.render(mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
