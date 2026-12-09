package net.industrialnexus.machines.machine.processing;

import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Conversor de materiais ({@code OreDictionaryConverterTile}): o item do filtro define o material (a primeira tag
 * {@code c:} de minério, lingote, pepita, gema, pó, bloco, engrenagem ou placa). Tudo o que entra embaixo com essa
 * mesma tag vira o item do filtro, por exemplo lingotes de cobre de mods diferentes viram o mesmo. Não usa energia.
 */
public class OreDictionaryConverterBlockEntity extends MachineBlockEntity {
    private static final String[] PREFIXES = {"ores/", "ingots/", "nuggets/", "gems/", "dusts/", "storage_blocks/", "gears/", "plates/"};

    private final MachineInventory filter;
    private final MachineInventory change;

    public OreDictionaryConverterBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.OREDICTIONARY_CONVERTER.get(), pos, state, 0);
        this.filter = addInventory("filter", 1, DyeColor.BLUE, 8, 25, 1, stack -> materialTag(stack) != null, false).setSlotLimit(1);
        this.change = addInventory("change", 9, DyeColor.ORANGE, 8, 61, 9, this::acceptsChange, true);
    }

    /** A tag de material que o conversor usa para este item, ou null. */
    public static @Nullable TagKey<Item> materialTag(ItemStack stack) {
        if (stack.isEmpty()) return null;
        return BuiltInRegistries.ITEM.wrapAsHolder(stack.getItem()).tags()
                .filter(tag -> tag.location().getNamespace().equals("c") && startsWithPrefix(tag.location().getPath()))
                .findFirst().orElse(null);
    }

    private static boolean startsWithPrefix(String path) {
        for (String prefix : PREFIXES) {
            if (path.startsWith(prefix)) return true;
        }
        return false;
    }

    private boolean acceptsChange(ItemStack stack) {
        ItemStack target = this.filter.getItem(0);
        TagKey<Item> tag = materialTag(target);
        return tag != null && !ItemStack.isSameItem(target, stack) && stack.is(tag);
    }

    @Override
    public void serverTick() {
        ItemStack target = this.filter.getItem(0);
        TagKey<Item> tag = materialTag(target);
        if (tag == null) return;
        for (int slot = 0; slot < this.change.size(); slot++) {
            ItemStack stack = this.change.getItem(slot);
            if (stack.isEmpty() || ItemStack.isSameItemSameComponents(stack, target) || !stack.is(tag)) continue;
            this.change.container().setItem(slot, target.copyWithCount(stack.getCount()));
        }
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.text(30, 26, menu -> {
            ItemStack target = menu.machine() instanceof OreDictionaryConverterBlockEntity converter ? converter.filter.getItem(0) : ItemStack.EMPTY;
            return target.isEmpty() ? Component.empty()
                    : Component.translatable("gui.industrialnexus.ore_converter.mod", BuiltInRegistries.ITEM.getKey(target.getItem()).getNamespace());
        });
        gui.text(30, 38, menu -> {
            ItemStack target = menu.machine() instanceof OreDictionaryConverterBlockEntity converter ? converter.filter.getItem(0) : ItemStack.EMPTY;
            TagKey<Item> tag = materialTag(target);
            return tag == null ? Component.empty() : Component.translatable("gui.industrialnexus.ore_converter.tag", tag.location().toString());
        });
    }

    public MachineInventory filter() {
        return this.filter;
    }

    public MachineInventory change() {
        return this.change;
    }
}
