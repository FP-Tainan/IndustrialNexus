package net.industrialnexus.machines.machine.ore;

import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Processador de minério ({@code OreProcessorTile}): quebra minérios pegos com toque suave e devolve os drops normais
 * (carvão, diamante, redstone...). Com essência no tanque quebra com fortuna: 200 CL por nível, até Fortuna III.
 * Só aceita minérios que soltam outra coisa que não eles mesmos. 1.000 FE a 40 FE/t.
 */
public class OreProcessorBlockEntity extends ElectricMachineBlockEntity {
    public static final int ESSENCE_PER_FORTUNE = 200;
    private static final TagKey<Item> ORES = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ores"));

    private final MachineInventory input;
    private final MachineTank essence;
    private final MachineInventory output;

    public OreProcessorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.ORE_PROCESSOR.get(), pos, state, 1_000, 40);
        this.input = addInventory("input", 3, DyeColor.BLUE, 48, 25, 1, this::acceptsOre, false);
        this.essence = addTank("essence", 8_000, DyeColor.GREEN, 70, 25, variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.ESSENCE)), true, false);
        this.output = addInventory("output", 9, DyeColor.ORANGE, 110, 25, 3, stack -> false, true);
    }

    /** Minério em bloco que solta outra coisa; no cliente só confere a tag. */
    private boolean acceptsOre(ItemStack stack) {
        if (!stack.is(ORES) || !(stack.getItem() instanceof BlockItem blockItem)) return false;
        if (!(this.level instanceof ServerLevel serverLevel)) return true;
        List<ItemStack> drops = drops(serverLevel, blockItem.getBlock(), 0);
        return !drops.isEmpty() && !drops.getFirst().is(stack.getItem());
    }

    public int fortuneLevel() {
        for (int level = 3; level > 0; level--) {
            if (level * ESSENCE_PER_FORTUNE <= this.essence.amountMb()) return level;
        }
        return 0;
    }

    private List<ItemStack> drops(ServerLevel level, Block block, int fortune) {
        ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
        if (fortune > 0) tool.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), fortune);
        return Block.getDrops(block.defaultBlockState(), level, this.worldPosition, null, null, tool);
    }

    @Override
    protected float work() {
        if (!(this.level instanceof ServerLevel serverLevel)) return 0;
        for (int slot = 0; slot < this.input.size(); slot++) {
            ItemStack stack = this.input.getItem(slot);
            if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) continue;
            int fortune = fortuneLevel();
            List<ItemStack> drops = drops(serverLevel, blockItem.getBlock(), fortune);
            for (ItemStack drop : drops) {
                if (!this.output.fits(drop)) return 0;
            }
            for (ItemStack drop : drops) this.output.insert(drop, false);
            if (fortune > 0) this.essence.drain(fortune * ESSENCE_PER_FORTUNE * MachineTank.MB);
            stack.shrink(1);
            this.input.container().setChanged();
            return 1;
        }
        return 0;
    }

    public MachineInventory input() {
        return this.input;
    }

    public MachineTank essence() {
        return this.essence;
    }

    public MachineInventory output() {
        return this.output;
    }
}
