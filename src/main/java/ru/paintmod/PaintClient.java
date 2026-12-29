package ru.paintmod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.render.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.event.client.ClientTickCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

public class PaintClient implements ClientModInitializer {
    private boolean applied = false;

    @Override
    public void onInitializeClient() {
        PaintMod.openEditor = context -> {
            Minecraft mc = Minecraft.getInstance();
            TextureAtlasSprite sprite = Textures.spriteAt(
                context.getLevel().getBlockState(context.getClickedPos()), context.getClickedFace());
            if (sprite != null) mc.setScreen(new PaintScreen(sprite));
        };
        PaintMod.openGear = context -> Minecraft.getInstance().setScreen(
            new GearScreen(context.getLevel().getBlockState(context.getClickedPos()).getBlock()));
        BlockEntityRendererRegistry.INSTANCE.register(CutBlockEntity.class, new CutRenderer());
        // При входе в мир возвращаем сохранённые перекраски
        ClientTickCallback.EVENT.register(mc -> {
            if (mc.level == null) {
                applied = false;
            } else if (!applied) {
                applied = true;
                Textures.restoreApplied();
            }
        });
    }
}
