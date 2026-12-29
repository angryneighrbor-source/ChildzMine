package ru.paintmod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Падение, вечный огонь, взрыв и ожог: проверяются рядом с игроками. */
public class Behaviors {
    private static int ticks = 0;

    public static void tick(MinecraftServer server) {
        if (++ticks % 10 != 0) return;
        for (Player player : server.getPlayerList().getPlayers()) {
            Level level = player.level;
            BlockPos center = new BlockPos(player);
            for (int x = -16; x <= 16; x++)
                for (int y = -8; y <= 8; y++)
                    for (int z = -16; z <= 16; z++)
                        update(level, center.offset(x, y, z));
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(16))) {
                BlockPos feet = new BlockPos(e);
                if (hot(level, feet) || hot(level, feet.below())) e.hurt(DamageSource.HOT_FLOOR, 1.0F);
            }
        }
    }

    private static boolean hot(Level level, BlockPos pos) {
        return Props.get(level.getBlockState(pos).getBlock(), Props.HOT) == 1;
    }

    private static void update(Level level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return;
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return;
        Block block = state.getBlock();
        if (Props.get(block, Props.TNT) == 1) {
            for (Direction d : Direction.values()) {
                Block near = level.getBlockState(pos.relative(d)).getBlock();
                // Свой вечный огонь не взрывает блок
                boolean ownFire = d == Direction.UP && Props.get(block, Props.FIRE) == 1;
                if (!ownFire && (near == Blocks.FIRE || near == Blocks.LAVA)) {
                    level.removeBlock(pos, false);
                    level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        4.0F, Explosion.BlockInteraction.BREAK);
                    return;
                }
            }
        }
        if (Props.get(block, Props.FIRE) == 1 && level.getBlockState(pos.above()).isAir())
            level.setBlockAndUpdate(pos.above(), Blocks.FIRE.defaultBlockState());
        if (Props.get(block, Props.FALL) == 1 && pos.getY() > 0 && level.getBlockState(pos.below()).isAir())
            level.addFreshEntity(new FallingBlockEntity(level,
                pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, state));
    }
}
