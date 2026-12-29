package ru.paintmod;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.world.level.block.Block;

public class GearScreen extends Screen {
    private static final String[] HARDNESS = {"обычная", "земля", "дерево", "камень", "железо", "обсидиан", "бедрок"};
    private static final String[] LABELS = {"Твёрдость", "Можно пройти", "Падает как песок", "Даёт энергию",
        "Вечный огонь", "Взрывается от огня", "Жжётся как лава", "Светится", "Прозрачный"};
    private final Block block;

    public GearScreen(Block block) {
        super(new TextComponent("Gear"));
        this.block = block;
    }

    @Override
    protected void init() {
        for (int i = 0; i < LABELS.length; i++) {
            final int key = i;
            int v = Props.get(block, key);
            String value = key == Props.HARD ? HARDNESS[v] : (v == 1 ? "§aда" : "обычно");
            addButton(new Button(width / 2 - 155 + (i % 2) * 157, 40 + (i / 2) * 24, 153, 20,
                LABELS[i] + ": " + value, b -> {
                    Props.set(block, key, (v + 1) % (key == Props.HARD ? HARDNESS.length : 2));
                    changed();
                }));
        }
        addButton(new Button(width / 2 - 100, 170, 200, 20, "Сбросить свойства", b -> {
            Props.reset(block);
            changed();
        }));
    }

    private void changed() {
        minecraft.levelRenderer.allChanged();
        buttons.clear();
        children.clear();
        init();
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        renderBackground();
        drawCenteredString(font, block.getDescriptionId().replace("block.minecraft.", "Блок: "),
            width / 2, 20, 0xFFFFFF);
        super.render(mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
