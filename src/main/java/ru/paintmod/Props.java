package ru.paintmod;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.world.level.block.Block;

/** Свойства, изменённые шестерёнкой (для каждого вида блока). */
public class Props {
    public static final int HARD = 0, PASS = 1, FALL = 2, POWER = 3, FIRE = 4, TNT = 5, HOT = 6, LIGHT = 7, GLASS = 8;
    private static final Map<Block, int[]> MAP = new ConcurrentHashMap<>();

    private static Path file() {
        return FabricLoader.getInstance().getGameDir().resolve("config/paintmod/blocks.properties");
    }

    public static int get(Block block, int key) {
        int[] v = MAP.get(block);
        return v == null ? 0 : v[key];
    }

    public static void set(Block block, int key, int value) {
        MAP.computeIfAbsent(block, b -> new int[9])[key] = value;
        save();
    }

    public static void setGlass(Block block, boolean on) {
        if (on) MAP.computeIfAbsent(block, b -> new int[9])[GLASS] = 1;
        else if (MAP.containsKey(block)) MAP.get(block)[GLASS] = 0;
    }

    public static void reset(Block block) {
        MAP.remove(block);
        save();
    }

    public static void save() {
        Properties p = new Properties();
        MAP.forEach((block, v) -> {
            StringBuilder s = new StringBuilder();
            for (int x : v) s.append(x).append(',');
            p.setProperty(Registry.BLOCK.getKey(block).toString(), s.toString());
        });
        try {
            Files.createDirectories(file().getParent());
            try (OutputStream out = Files.newOutputStream(file())) {
                p.store(out, null);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void load() {
        if (!Files.exists(file())) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file())) {
            p.load(in);
            for (Block block : Registry.BLOCK) {
                String s = p.getProperty(Registry.BLOCK.getKey(block).toString());
                if (s == null) continue;
                String[] parts = s.split(",");
                int[] v = new int[9];
                for (int i = 0; i < v.length && i < parts.length; i++) v[i] = Integer.parseInt(parts[i]);
                MAP.put(block, v);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
