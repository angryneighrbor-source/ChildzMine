package ru.paintmod;

import java.util.function.Consumer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.server.ServerTickCallback;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public class PaintMod implements ModInitializer {
    // Заполняется только на клиенте
    public static Consumer<UseOnContext> openEditor = c -> {};

    public static Consumer<UseOnContext> openGear = c -> {};

    @Override
    public void onInitialize() {
        Item gear = new Item(new Item.Properties().stacksTo(1).tab(CreativeModeTab.TAB_TOOLS)) {
            @Override
            public InteractionResult useOn(UseOnContext context) {
                if (context.getLevel().isClientSide) openGear.accept(context);
                return InteractionResult.SUCCESS;
            }
        };
        Registry.register(Registry.ITEM, new ResourceLocation("paintmod", "gear"), gear);
        CutBlock.register();
        Props.load();
        ServerTickCallback.EVENT.register(Behaviors::tick);
        Item brush = new Item(new Item.Properties().stacksTo(1).tab(CreativeModeTab.TAB_TOOLS)) {
            @Override
            public InteractionResult useOn(UseOnContext context) {
                if (context.getLevel().isClientSide) openEditor.accept(context);
                return InteractionResult.SUCCESS;
            }
        };
        Registry.register(Registry.ITEM, new ResourceLocation("paintmod", "brush"), brush);
    }
}
