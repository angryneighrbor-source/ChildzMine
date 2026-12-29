package ru.paintmod;

import net.fabricmc.fabric.api.block.entity.BlockEntityClientSerializable;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Помнит, из какого блока вырезана деталь и какой она формы. */
public class CutBlockEntity extends BlockEntity implements BlockEntityClientSerializable {
    public String material = "minecraft:stone";
    public int shape = 0;

    public CutBlockEntity() {
        super(CutBlock.TYPE);
    }

    public Block materialBlock() {
        Block b = Registry.BLOCK.get(new ResourceLocation(material));
        return b == Blocks.AIR ? Blocks.STONE : b;
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        fromClientTag(tag);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        return toClientTag(super.save(tag));
    }

    @Override
    public void fromClientTag(CompoundTag tag) {
        material = tag.getString("mat");
        shape = tag.getInt("shape");
    }

    @Override
    public CompoundTag toClientTag(CompoundTag tag) {
        tag.putString("mat", material);
        tag.putInt("shape", shape);
        return tag;
    }
}
