package ru.paintmod.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.paintmod.CutBlock;
import ru.paintmod.Props;

@Mixin(BlockState.class)
public class BlockStateMixin {
    private int paintmod$get(int key) {
        return Props.get(((BlockState) (Object) this).getBlock(), key);
    }

    @Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
    private void paintmod$hardness(BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        int v = paintmod$get(Props.HARD);
        float[] values = {0, 0.5F, 2.0F, 1.5F, 5.0F, 50.0F, -1.0F};
        if (v > 0) cir.setReturnValue(values[v]);
    }

    @Inject(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
        at = @At("HEAD"), cancellable = true)
    private void paintmod$pass(BlockGetter level, BlockPos pos, CollisionContext context,
                               CallbackInfoReturnable<VoxelShape> cir) {
        if (paintmod$get(Props.PASS) == 1) cir.setReturnValue(Shapes.empty());
    }

    @Inject(method = "isSignalSource", at = @At("HEAD"), cancellable = true)
    private void paintmod$source(CallbackInfoReturnable<Boolean> cir) {
        if (paintmod$get(Props.POWER) == 1) cir.setReturnValue(true);
    }

    @Inject(method = "getSignal", at = @At("HEAD"), cancellable = true)
    private void paintmod$signal(BlockGetter level, BlockPos pos, Direction side, CallbackInfoReturnable<Integer> cir) {
        if (paintmod$get(Props.POWER) == 1) cir.setReturnValue(15);
    }

    @Inject(method = "getLightEmission", at = @At("HEAD"), cancellable = true)
    private void paintmod$light(CallbackInfoReturnable<Integer> cir) {
        if (paintmod$get(Props.LIGHT) == 1) cir.setReturnValue(15);
    }

    @Inject(method = "canOcclude", at = @At("HEAD"), cancellable = true)
    private void paintmod$occlude(CallbackInfoReturnable<Boolean> cir) {
        if (paintmod$get(Props.GLASS) == 1 || ((BlockState) (Object) this).getBlock() instanceof CutBlock) cir.setReturnValue(false);
    }
}
