package ru.paintmod;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.lwjgl.opengl.GL11;

/** Рисует деталь текстурами исходного блока (в том числе перекрашенными). */
public class CutRenderer extends BlockEntityRenderer<CutBlockEntity> {
    // Углы граней: для каждой вершины 0 берёт минимум, 1 берёт максимум (x, y, z)
    private static final int[][][] FACES = {
        {{0,0,1},{0,0,0},{1,0,0},{1,0,1}},
        {{0,1,0},{0,1,1},{1,1,1},{1,1,0}},
        {{1,1,0},{1,0,0},{0,0,0},{0,1,0}},
        {{0,1,1},{0,0,1},{1,0,1},{1,1,1}},
        {{0,1,0},{0,0,0},{0,0,1},{0,1,1}},
        {{1,1,1},{1,0,1},{1,0,0},{1,1,0}}
    };
    private static final float[] SHADE = {0.5F, 1.0F, 0.8F, 0.8F, 0.6F, 0.6F};

    @Override
    public void render(CutBlockEntity be, double x, double y, double z, float partial, int destroy) {
        if (be.getLevel() == null) return;
        BlockState material = be.materialBlock().defaultBlockState();
        Minecraft.getInstance().getTextureManager().bind(TextureAtlas.LOCATION_BLOCKS);
        GlStateManager.disableLighting();
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        for (double[] box : CutBlock.boxes(be.getLevel(), be.getBlockPos())) {
            Direction[] order = {Direction.DOWN, Direction.UP, Direction.NORTH,
                Direction.SOUTH, Direction.WEST, Direction.EAST};
            for (int f = 0; f < 6; f++) {
                TextureAtlasSprite sprite = Textures.spriteAt(material, order[f]);
                GL11.glColor4f(SHADE[f], SHADE[f], SHADE[f], 1);
                GL11.glBegin(GL11.GL_QUADS);
                for (int[] c : FACES[f]) {
                    double px = box[c[0] * 3], py = box[1 + c[1] * 3], pz = box[2 + c[2] * 3];
                    double u = f < 2 ? px : f < 4 ? px : pz;
                    double v = f < 2 ? pz : 16 - py;
                    GL11.glTexCoord2f(sprite.getU(u), sprite.getV(v));
                    GL11.glVertex3d(px / 16, py / 16, pz / 16);
                }
                GL11.glEnd();
            }
        }
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glPopMatrix();
        GlStateManager.enableLighting();
    }
}
