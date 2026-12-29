package ru.paintmod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CutBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final String[] SHAPES = {"Ступеньки", "Плита", "Забор", "Стенка", "Панель", "Ковёр", "Столбик"};
    public static BlockEntityType<CutBlockEntity> TYPE;
    private static Item piece;

    private CutBlock() {
        super(Block.Properties.of(Material.STONE).strength(1.5F, 6.0F).dynamicShape());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public static void register() {
        ResourceLocation id = new ResourceLocation("paintmod", "cut");
        CutBlock block = new CutBlock();
        Registry.register(Registry.BLOCK, id, block);
        TYPE = Registry.register(Registry.BLOCK_ENTITY_TYPE, id,
            BlockEntityType.Builder.of(CutBlockEntity::new, block).build(null));
        piece = new BlockItem(block, new Item.Properties()) {
            @Override
            public Component getName(ItemStack stack) {
                CompoundTag t = stack.getTagElement("BlockEntityTag");
                if (t == null) return super.getName(stack);
                Block mat = Registry.BLOCK.get(new ResourceLocation(t.getString("mat")));
                return new TextComponent(SHAPES[t.getInt("shape")] + ": ")
                    .append(new TranslatableComponent(mat.getDescriptionId()));
            }
        };
        Registry.register(Registry.ITEM, id, piece);
        Registry.register(Registry.ITEM, new ResourceLocation("paintmod", "cutter"), new Cutter());
    }

    private static class Cutter extends Item {
        Cutter() {
            super(new Item.Properties().stacksTo(1).tab(CreativeModeTab.TAB_TOOLS));
        }

        private void next(Level level, Player player, ItemStack stack) {
            if (level.isClientSide) return;
            int shape = (stack.getOrCreateTag().getInt("shape") + 1) % SHAPES.length;
            stack.getOrCreateTag().putInt("shape", shape);
            player.displayClientMessage(new TextComponent("Форма: " + SHAPES[shape]), true);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player.isSneaking()) next(level, player, stack);
            return new InteractionResultHolder<>(InteractionResult.SUCCESS, stack);
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            Player player = context.getPlayer();
            Level level = context.getLevel();
            if (player.isSneaking()) {
                next(level, player, context.getItemInHand());
            } else if (!level.isClientSide) {
                BlockState state = level.getBlockState(context.getClickedPos());
                if (state.getBlock() instanceof CutBlock) return InteractionResult.SUCCESS;
                CompoundTag tag = new CompoundTag();
                tag.putString("mat", Registry.BLOCK.getKey(state.getBlock()).toString());
                tag.putInt("shape", context.getItemInHand().getOrCreateTag().getInt("shape"));
                ItemStack result = new ItemStack(piece, 16);
                result.addTagElement("BlockEntityTag", tag);
                player.inventory.add(result);
            }
            return InteractionResult.SUCCESS;
        }
    }

    private static boolean connects(BlockGetter level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return s.getBlock() instanceof CutBlock || s.getMaterial().isSolid();
    }

    /** Части детали: x1, y1, z1, x2, y2, z2 в шестнадцатых долях блока. */
    public static List<double[]> boxes(BlockGetter level, BlockPos pos) {
        List<double[]> list = new ArrayList<>();
        BlockEntity be = level.getBlockEntity(pos);
        BlockState state = level.getBlockState(pos);
        if (!(be instanceof CutBlockEntity) || !(state.getBlock() instanceof CutBlock)) {
            list.add(new double[] {0, 0, 0, 16, 16, 16});
            return list;
        }
        int shape = ((CutBlockEntity) be).shape;
        Direction facing = state.getValue(FACING);
        if (shape == 0) {
            list.add(new double[] {0, 0, 0, 16, 8, 16});
            if (facing == Direction.NORTH) list.add(new double[] {0, 8, 0, 16, 16, 8});
            else if (facing == Direction.SOUTH) list.add(new double[] {0, 8, 8, 16, 16, 16});
            else if (facing == Direction.WEST) list.add(new double[] {0, 8, 0, 8, 16, 16});
            else list.add(new double[] {8, 8, 0, 16, 16, 16});
        } else if (shape == 1) {
            list.add(new double[] {0, 0, 0, 16, 8, 16});
        } else if (shape == 5) {
            list.add(new double[] {0, 0, 0, 16, 1, 16});
        } else if (shape == 6) {
            list.add(new double[] {4, 0, 4, 12, 16, 12});
        } else {
            // Забор, стенка и панель тянутся к соседям
            double a = shape == 2 ? 6 : shape == 3 ? 4 : 7, b = 16 - a;
            list.add(new double[] {a, 0, a, b, 16, b});
            double[][] ys = shape == 2 ? new double[][] {{6, 9}, {12, 15}}
                : new double[][] {{0, shape == 3 ? 14 : 16}};
            for (double[] y : ys) {
                if (connects(level, pos.north())) list.add(new double[] {7, y[0], 0, 9, y[1], a});
                if (connects(level, pos.south())) list.add(new double[] {7, y[0], b, 9, y[1], 16});
                if (connects(level, pos.west())) list.add(new double[] {0, y[0], 7, a, y[1], 9});
                if (connects(level, pos.east())) list.add(new double[] {b, y[0], 7, 16, y[1], 9});
            }
        }
        return list;
    }

    private static VoxelShape shapeOf(BlockGetter level, BlockPos pos, boolean collision) {
        BlockEntity be = level.getBlockEntity(pos);
        boolean tall = collision && be instanceof CutBlockEntity
            && (((CutBlockEntity) be).shape == 2 || ((CutBlockEntity) be).shape == 3);
        VoxelShape result = Shapes.empty();
        for (double[] b : boxes(level, pos))
            result = Shapes.or(result, Block.box(b[0], b[1], b[2], b[3], tall ? 24 : b[4], b[5]));
        return result;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeOf(level, pos, false);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeOf(level, pos, true);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockEntity newBlockEntity(BlockGetter level) {
        return new CutBlockEntity();
    }
}
