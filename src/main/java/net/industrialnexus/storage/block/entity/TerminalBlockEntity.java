package net.industrialnexus.storage.block.entity;

import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

/** O que o terminal guarda: as cinco casas de Disco de Visão do painel ao lado da tela. */
public class TerminalBlockEntity extends BlockEntity {
    public static final int VIEW_SLOTS = 5;

    private final SimpleContainer views = new SimpleContainer(VIEW_SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            TerminalBlockEntity.this.setChanged();
        }
    };

    public TerminalBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.TERMINAL.get(), pos, state);
    }

    public SimpleContainer views() {
        return this.views;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        List<ItemStack> stacks = new ArrayList<>(VIEW_SLOTS);
        for (int slot = 0; slot < VIEW_SLOTS; slot++) stacks.add(this.views.getItem(slot));
        output.store("views", ItemStack.OPTIONAL_CODEC.listOf(), stacks);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        List<ItemStack> stacks = input.read("views", ItemStack.OPTIONAL_CODEC.listOf()).orElse(List.of());
        for (int slot = 0; slot < VIEW_SLOTS; slot++) this.views.setItem(slot, slot < stacks.size() ? stacks.get(slot) : ItemStack.EMPTY);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null) Containers.dropContents(this.level, pos, this.views);
    }
}
