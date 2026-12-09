package net.industrialnexus.machines.machine.processing;

import net.industrialnexus.machines.item.AddonItem;
import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Fábrica de pedra ({@code MaterialStoneWorkFactoryTile}): gera pedregulho na primeira coluna e passa o material
 * adiante por 4 etapas configuráveis (fundir, craft 2×2, moer, craft 3×3), cada coluna despejando na seguinte.
 * Moer faz pedregulho → cascalho → areia → silício (se algum mod tiver {@code c:silicon}). Uma operação por ciclo,
 * 400 FE a 40 FE/t; o upgrade de velocidade multiplica o que sai de fundir e moer.
 */
public class MaterialStoneworkFactoryBlockEntity extends ElectricMachineBlockEntity {
    public enum Mode { NONE, FURNACE, CRAFT_SMALL, GRIND, CRAFT_BIG }

    public static final int GROUPS = 5;
    private static final DyeColor[] COLORS = {DyeColor.YELLOW, DyeColor.BLUE, DyeColor.GREEN, DyeColor.ORANGE, DyeColor.PURPLE};
    private static final TagKey<Item> SILICON = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "silicon"));

    private final MachineInventory[] groups = new MachineInventory[GROUPS];
    private final Mode[] modes = new Mode[GROUPS];
    private final Map<Item, ItemStack> smallCrafts = new HashMap<>();
    private final Map<Item, ItemStack> bigCrafts = new HashMap<>();

    public MaterialStoneworkFactoryBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.MATERIAL_STONEWORK_FACTORY.get(), pos, state, 400, 40);
        for (int i = 0; i < GROUPS; i++) {
            this.groups[i] = addInventory("group_" + i, 2, COLORS[i], 50 + i * 24, 25, 1, stack -> false, true);
            this.modes[i] = Mode.NONE;
        }
    }

    @Override
    protected float work() {
        if (!(this.level instanceof ServerLevel serverLevel)) return 0;
        int speed = 1 << addonTier(AddonItem.Type.SPEED);
        // etapas do fim para o começo, para abrir espaço antes de encher
        for (int i = GROUPS - 2; i >= 0; i--) {
            MachineInventory from = this.groups[i];
            MachineInventory to = this.groups[i + 1];
            for (int slot = 0; slot < from.size(); slot++) {
                ItemStack stack = from.getItem(slot);
                if (stack.isEmpty()) continue;
                int used = 1;
                ItemStack result = switch (this.modes[i]) {
                    case NONE -> ItemStack.EMPTY;
                    case FURNACE -> smelt(serverLevel, stack).copyWithCount(speed);
                    case GRIND -> crush(stack).copyWithCount(speed);
                    case CRAFT_SMALL, CRAFT_BIG -> {
                        int size = this.modes[i] == Mode.CRAFT_SMALL ? 2 : 3;
                        used = size * size;
                        yield stack.getCount() >= used ? craft(serverLevel, stack, size) : ItemStack.EMPTY;
                    }
                };
                if (result.isEmpty() || !to.fits(result)) continue;
                to.insert(result, false);
                stack.shrink(used);
                from.container().setChanged();
                return 1;
            }
        }
        ItemStack cobblestone = new ItemStack(Items.COBBLESTONE);
        if (!this.groups[0].fits(cobblestone)) return 0;
        this.groups[0].insert(cobblestone, false);
        return 1;
    }

    private static ItemStack smelt(ServerLevel level, ItemStack stack) {
        SingleRecipeInput input = new SingleRecipeInput(stack.copyWithCount(1));
        return level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level).map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    private static ItemStack crush(ItemStack stack) {
        if (stack.is(Items.COBBLESTONE)) return new ItemStack(Items.GRAVEL);
        if (stack.is(Items.GRAVEL)) return new ItemStack(Items.SAND);
        if (stack.is(Items.SAND)) {
            for (Holder<Item> silicon : BuiltInRegistries.ITEM.getTagOrEmpty(SILICON)) return new ItemStack(silicon);
        }
        return ItemStack.EMPTY;
    }

    /** Resultado de encher a grade n×n com o mesmo item (guardado por item). */
    private ItemStack craft(ServerLevel level, ItemStack stack, int size) {
        Map<Item, ItemStack> cache = size == 2 ? this.smallCrafts : this.bigCrafts;
        return cache.computeIfAbsent(stack.getItem(), item -> {
            CraftingInput input = CraftingInput.of(size, size, Collections.nCopies(size * size, stack.copyWithCount(1)));
            return level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level).map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
        }).copy();
    }

    public Mode mode(int group) {
        return this.modes[group];
    }

    public void setMode(int group, Mode mode) {
        this.modes[group] = mode;
        setChanged();
    }

    public MachineInventory group(int index) {
        return this.groups[index];
    }

    @Override
    public boolean handleButton(int id, Player player) {
        if (id < 0 || id >= GROUPS - 1) return false;
        setMode(id, Mode.values()[(this.modes[id].ordinal() + 1) % Mode.values().length]);
        return true;
    }

    @Override
    protected int extraData(int index) {
        return index < GROUPS ? this.modes[index].ordinal() : 0;
    }

    @Override
    protected void buildGui(MachineGui gui) {
        for (int i = 0; i < GROUPS - 1; i++) {
            int group = i;
            gui.button(group, 48 + i * 24, 64, 22, 12, menu ->
                    Component.translatable("gui.industrialnexus.stonework." + Mode.values()[menu.extra(group)].name().toLowerCase()));
        }
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        super.saveMachine(output);
        for (int i = 0; i < GROUPS; i++) output.putInt("mode_" + i, this.modes[i].ordinal());
    }

    @Override
    protected void loadMachine(ValueInput input) {
        super.loadMachine(input);
        for (int i = 0; i < GROUPS; i++) {
            int index = input.getIntOr("mode_" + i, 0);
            this.modes[i] = index >= 0 && index < Mode.values().length ? Mode.values()[index] : Mode.NONE;
        }
    }
}
