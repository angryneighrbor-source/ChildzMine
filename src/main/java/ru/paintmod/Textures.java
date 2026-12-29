package ru.paintmod;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.lwjgl.opengl.GL11;

public class Textures {
    private static File dir() {
        return new File(Minecraft.getInstance().gameDirectory, "config/paintmod");
    }

    public static File slot(int n) {
        return new File(dir(), "slots/" + n + ".png");
    }

    private static TextureAtlasSprite spriteOf(BakedQuad quad) {
        try {
            for (Field f : BakedQuad.class.getDeclaredFields()) {
                if (f.getType() == TextureAtlasSprite.class) {
                    f.setAccessible(true);
                    return (TextureAtlasSprite) f.get(quad);
                }
            }
        } catch (IllegalAccessException e) {
            e.printStackTrace();
        }
        return null;
    }

    public static TextureAtlasSprite spriteAt(BlockState state, Direction face) {
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        List<BakedQuad> quads = model.getQuads(state, face, new Random(0));
        if (quads.isEmpty()) quads = model.getQuads(state, null, new Random(0));
        return quads.isEmpty() ? model.getParticleIcon() : spriteOf(quads.get(0));
    }

    private static int swapRB(int c) {
        return (c & 0xFF00FF00) | ((c >> 16) & 0xFF) | ((c & 0xFF) << 16);
    }

    /** Текстура из ресурсов игры, пиксели в формате ARGB. */
    public static int[] original(TextureAtlasSprite sprite) {
        int w = sprite.getWidth(), h = sprite.getHeight();
        int[] px = new int[w * h];
        ResourceLocation n = sprite.getName();
        ResourceLocation file = new ResourceLocation(n.getNamespace(), "textures/" + n.getPath() + ".png");
        try (Resource res = Minecraft.getInstance().getResourceManager().getResource(file);
             InputStream in = res.getInputStream();
             NativeImage img = NativeImage.read(in)) {
            for (int y = 0; y < h; y++)
                for (int x = 0; x < w; x++)
                    px[y * w + x] = swapRB(img.getPixelRGBA(x % img.getWidth(), y % img.getHeight()));
        } catch (Exception e) {
            e.printStackTrace();
        }
        return px;
    }

    /** Заменяет участок атласа блоков (включая уменьшенные mip-копии). */
    public static void upload(TextureAtlasSprite sprite, int[] px, int sw, int sh) {
        Minecraft.getInstance().getTextureManager().bind(TextureAtlas.LOCATION_BLOCKS);
        int atlasW = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
        int atlasH = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        int x0 = Math.round(sprite.getU0() * atlasW);
        int y0 = Math.round(sprite.getV0() * atlasH);
        for (int level = 0; level <= 4; level++) {
            if (GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, level, GL11.GL_TEXTURE_WIDTH) == 0) break;
            int w = sprite.getWidth() >> level, h = sprite.getHeight() >> level;
            if (w == 0 || h == 0) break;
            try (NativeImage img = new NativeImage(w, h, false)) {
                for (int y = 0; y < h; y++)
                    for (int x = 0; x < w; x++)
                        img.setPixelRGBA(x, y, swapRB(px[(y * sh / h) * sw + x * sw / w]));
                img.upload(level, x0 >> level, y0 >> level, false);
            }
        }
    }

    private static Set<TextureAtlasSprite> spritesOf(Block block) {
        Set<TextureAtlasSprite> set = new HashSet<>();
        BlockState state = block.defaultBlockState();
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        for (Direction d : Direction.values())
            for (BakedQuad q : model.getQuads(state, d, new Random(0))) set.add(spriteOf(q));
        for (BakedQuad q : model.getQuads(state, null, new Random(0))) set.add(spriteOf(q));
        set.remove(null);
        return set;
    }

    private static Set<TextureAtlasSprite> allSprites() {
        Set<TextureAtlasSprite> set = new HashSet<>();
        for (Block block : Registry.BLOCK) set.addAll(spritesOf(block));
        return set;
    }

    private static boolean hasHoles(int[] px) {
        for (int c : px) if ((c >>> 24) < 255) return true;
        return false;
    }

    private static void write(File file, int[] px, int w, int h) {
        try {
            file.getParentFile().mkdirs();
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            img.setRGB(0, 0, w, h, px, 0, w);
            ImageIO.write(img, "png", file);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void save(int n, int[] px, int w, int h) {
        write(slot(n), px, w, h);
    }

    public static BufferedImage read(File file) {
        try {
            return file.isFile() ? ImageIO.read(file) : null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static void applyOne(TextureAtlasSprite sprite, int[] px, int w, int h) {
        upload(sprite, px, w, h);
        for (Block block : Registry.BLOCK)
            if (spritesOf(block).contains(sprite)) Props.setGlass(block, hasHoles(px));
        Props.save();
        Minecraft.getInstance().levelRenderer.allChanged();
        ResourceLocation n = sprite.getName();
        write(new File(dir(), "applied/" + n.getNamespace() + "/" + n.getPath() + ".png"), px, w, h);
    }

    private static void delete(File f) {
        File[] children = f.listFiles();
        if (children != null) for (File c : children) delete(c);
        f.delete();
    }

    public static void applyAll(int[] px, int w, int h) {
        delete(new File(dir(), "applied"));
        write(new File(dir(), "all.png"), px, w, h);
        for (TextureAtlasSprite s : allSprites()) upload(s, px, w, h);
        for (Block block : Registry.BLOCK)
            if (block != Blocks.AIR) Props.setGlass(block, hasHoles(px));
        Props.save();
        Minecraft.getInstance().levelRenderer.allChanged();
    }

    public static void resetAll() {
        delete(new File(dir(), "applied"));
        delete(new File(dir(), "all.png"));
        for (Block block : Registry.BLOCK) Props.setGlass(block, false);
        Props.save();
        Minecraft.getInstance().reloadResourcePacks();
    }

    public static void restoreApplied() {
        BufferedImage all = read(new File(dir(), "all.png"));
        for (TextureAtlasSprite s : allSprites()) {
            ResourceLocation n = s.getName();
            BufferedImage one = read(new File(dir(), "applied/" + n.getNamespace() + "/" + n.getPath() + ".png"));
            BufferedImage img = one != null ? one : all;
            if (img == null) continue;
            int w = img.getWidth(), h = img.getHeight();
            upload(s, img.getRGB(0, 0, w, h, null, 0, w), w, h);
        }
    }
}
