package net.industrialnexus.storage.item;

import net.industrialnexus.energy.api.EnergyUnits;
import net.industrialnexus.energy.content.item.ElectricItem;
import net.industrialnexus.energy.content.item.EnergyItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

/**
 * Manipulador de Entropia: esquenta ou esfria o bloco clicado, gastando carga. Em pé esquenta: derrete gelo e neve,
 * assa o bloco como a fornalha faria (pedregulho vira pedra, areia vira vidro, minério solta o lingote) ou, se nada
 * disso serve, põe fogo. Agachado esfria: água vira gelo, lava vira obsidiana, o fogo apaga, a pedra racha.
 */
public class EntropyManipulatorItem extends ElectricItem {
    public static final long CAPACITY = EnergyUnits.fromCWh(8_000);
    public static final long OPERATION_ENERGY = EnergyUnits.fromCWh(80);

    private static final Map<Block, Block> COOLED = Map.of(
            Blocks.STONE, Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE,
            Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.MAGMA_BLOCK, Blocks.NETHERRACK);
    private static final Map<Block, Block> HEATED = Map.of(
            Blocks.ICE, Blocks.WATER, Blocks.PACKED_ICE, Blocks.WATER, Blocks.SNOW_BLOCK, Blocks.WATER, Blocks.OBSIDIAN, Blocks.LAVA);

    public EntropyManipulatorItem(Properties properties) {
        super(properties, CAPACITY, 20_000, 220);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        if (EnergyItems.getStored(stack) < OPERATION_ENERGY) {
            if (context.getPlayer() != null && !context.getLevel().isClientSide()) {
                context.getPlayer().sendOverlayMessage(Component.translatable("message.industrialnexus.entropy_manipulator.empty"));
            }
            return InteractionResult.FAIL;
        }
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        boolean heat = context.getPlayer() == null || !context.getPlayer().isShiftKeyDown();
        if (!apply(level, context.getClickedPos(), context.getClickedFace(), heat)) return InteractionResult.PASS;
        EnergyItems.use(stack, OPERATION_ENERGY);
        level.playSound(null, context.getClickedPos(), heat ? SoundEvents.FIRECHARGE_USE : SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.0F);
        return InteractionResult.SUCCESS;
    }

    /** Esquenta ou esfria o bloco (ou o que há encostado na face clicada); devolve se algo mudou. */
    public static boolean apply(ServerLevel level, BlockPos pos, Direction face, boolean heat) {
        BlockState state = level.getBlockState(pos);
        BlockPos front = pos.relative(face);
        BlockState ahead = level.getBlockState(front);
        if (!heat) {
            // o que está encostado na face vem primeiro: é assim que se alcança água, lava e fogo
            if (ahead.is(Blocks.FIRE) || ahead.is(Blocks.SOUL_FIRE)) return level.setBlockAndUpdate(front, Blocks.AIR.defaultBlockState());
            if (ahead.getFluidState().isSource() && ahead.is(Blocks.WATER)) return level.setBlockAndUpdate(front, Blocks.ICE.defaultBlockState());
            if (ahead.is(Blocks.LAVA)) {
                return level.setBlockAndUpdate(front, (ahead.getFluidState().isSource() ? Blocks.OBSIDIAN : Blocks.COBBLESTONE).defaultBlockState());
            }
            Block cooled = COOLED.get(state.getBlock());
            return cooled != null && level.setBlockAndUpdate(pos, cooled.defaultBlockState());
        }
        Block heated = HEATED.get(state.getBlock());
        if (heated != null) return level.setBlockAndUpdate(pos, heated.defaultBlockState());
        ItemStack asItem = new ItemStack(state.getBlock());
        if (!asItem.isEmpty() && state.getDestroySpeed(level, pos) >= 0) {
            SingleRecipeInput input = new SingleRecipeInput(asItem);
            ItemStack result = level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level)
                    .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
            if (!result.isEmpty()) {
                if (result.getItem() instanceof BlockItem block) return level.setBlockAndUpdate(pos, block.getBlock().defaultBlockState());
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                Block.popResource(level, pos, result);
                return true;
            }
        }
        if (ahead.isAir()) return level.setBlockAndUpdate(front, Blocks.FIRE.defaultBlockState());
        return false;
    }
}
