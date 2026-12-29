package ru.paintmod.mixin;

import net.minecraft.world.level.BlockLayer;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.paintmod.Props;

@Mixin(Block.class)
public class BlockMixin {
    @Inject(method = "getRenderLayer", at = @At("HEAD"), cancellable = true)
    private void paintmod$layer(CallbackInfoReturnable<BlockLayer> cir) {
        if (Props.get((Block) (Object) this, Props.GLASS) == 1) cir.setReturnValue(BlockLayer.TRANSLUCENT);
    }
}
