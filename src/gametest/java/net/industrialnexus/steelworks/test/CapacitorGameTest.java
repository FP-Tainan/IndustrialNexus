package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEComponents;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.ic2.block.MachineBlock;
import net.industrialnexus.ic2.block.entity.MachineBlockEntity;
import net.industrialnexus.ic2.registry.IC2AutoBlocks;
import net.industrialnexus.steelworks.block.CapacitorBlock;
import net.industrialnexus.steelworks.block.CapacitorBlock.SideConfig;
import net.industrialnexus.steelworks.block.entity.CapacitorBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Fatia 6a do Steelworks: capacitores com as faces configuradas pelo martelo. */
public class CapacitorGameTest {
    private static final int GENERATOR_FUEL_SLOT = 1;

    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos abs, Direction face) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Vec3 hit = Vec3.atCenterOf(abs).add(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.5));
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, abs, false));
    }

    private static SideConfig side(GameTestHelper helper, BlockPos abs, Direction direction) {
        return CapacitorBlock.config(helper.getLevel().getBlockState(abs), direction);
    }

    /** O martelo troca a face clicada (nada → entrada → saída → nada); agachado, a do lado oposto. */
    @GameTest(maxTicks = 20)
    public void hammerCyclesTheClickedSide(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 1, 2), SWBlocks.CAPACITOR_LV.get());
        BlockPos abs = helper.absolutePos(new BlockPos(2, 1, 2));
        helper.assertTrue(side(helper, abs, Direction.UP) == SideConfig.INPUT, "de fábrica, a face de cima deveria ser entrada");
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack hammer = new ItemStack(CEItems.HAMMER.get());
        SideConfig[] expected = {SideConfig.INPUT, SideConfig.OUTPUT, SideConfig.NONE};
        for (SideConfig config : expected) {
            click(helper, player, hammer, abs, Direction.NORTH);
            helper.assertTrue(side(helper, abs, Direction.NORTH) == config, "a face norte deveria ser " + config + ": " + side(helper, abs, Direction.NORTH));
        }
        player.setShiftKeyDown(true);
        click(helper, player, hammer, abs, Direction.NORTH);
        helper.assertTrue(side(helper, abs, Direction.SOUTH) == SideConfig.INPUT, "agachado, deveria trocar a face sul: " + side(helper, abs, Direction.SOUTH));
        helper.assertTrue(side(helper, abs, Direction.NORTH) == SideConfig.NONE, "agachado, a face norte não deveria mudar");
        helper.succeed();
    }

    /** Gerador em cima (entrada de fábrica) → capacitor com saída embaixo → BatBox: os dois enchem. */
    @GameTest(maxTicks = 300)
    public void capacitorChargesAndFeedsTheBatbox(GameTestHelper helper) {
        BlockPos batboxPos = new BlockPos(2, 1, 2), capacitorPos = new BlockPos(2, 2, 2), generator = new BlockPos(2, 3, 2);
        helper.setBlock(batboxPos, IC2AutoBlocks.BATBOX.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        helper.setBlock(capacitorPos, SWBlocks.CAPACITOR_LV.get().defaultBlockState()
                .setValue(CapacitorBlock.SIDES.get(Direction.DOWN), SideConfig.OUTPUT));
        helper.setBlock(generator, IC2AutoBlocks.GENERATOR.get());
        helper.getBlockEntity(generator, MachineBlockEntity.class).getInventory().setItem(GENERATOR_FUEL_SLOT, new ItemStack(Items.COAL));
        CapacitorBlockEntity capacitor = helper.getBlockEntity(capacitorPos, CapacitorBlockEntity.class);
        MachineBlockEntity batbox = helper.getBlockEntity(batboxPos, MachineBlockEntity.class);
        helper.succeedWhen(() -> {
            if (batbox.getStoredEnergy() <= 0) helper.fail("a BatBox ainda está vazia (capacitor: " + capacitor.storedEnergy() + ")");
        });
    }

    /** Quebrado, o capacitor cai com a energia e as faces; posto de novo, volta igual. */
    @GameTest(maxTicks = 20)
    public void brokenCapacitorKeepsEnergyAndSides(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos rel = new BlockPos(2, 1, 2);
        helper.setBlock(rel, SWBlocks.CAPACITOR_MV.get().defaultBlockState().setValue(CapacitorBlock.SIDES.get(Direction.EAST), SideConfig.OUTPUT));
        BlockPos abs = helper.absolutePos(rel);
        CapacitorBlockEntity capacitor = helper.getBlockEntity(rel, CapacitorBlockEntity.class);
        capacitor.setStoredEnergy(12_345L);
        level.destroyBlock(abs, true);
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(1.0),
                entity -> entity.getItem().is(SWBlocks.CAPACITOR_MV.get().asItem()));
        helper.assertTrue(drops.size() == 1, "deveria cair um capacitor: " + drops.size());
        ItemStack stack = drops.getFirst().getItem();
        Long energy = stack.get(CEComponents.STORED_ENERGY.get());
        helper.assertTrue(energy != null && energy == 12_345L, "o item deveria guardar a energia: " + energy);
        BlockItemStateProperties properties = stack.get(DataComponents.BLOCK_STATE);
        helper.assertTrue(properties != null && "out".equals(properties.properties().get("east")), "o item deveria guardar as faces: " + properties);

        BlockPos floor = new BlockPos(5, 1, 5);
        helper.setBlock(floor, Blocks.STONE);
        BlockPos floorAbs = helper.absolutePos(floor);
        click(helper, helper.makeMockServerPlayerInLevel(), stack, floorAbs, Direction.UP);
        BlockState placed = level.getBlockState(floorAbs.above());
        helper.assertTrue(placed.is(SWBlocks.CAPACITOR_MV.get()), "o capacitor deveria ter sido posto: " + placed);
        helper.assertTrue(CapacitorBlock.config(placed, Direction.EAST) == SideConfig.OUTPUT, "a face leste deveria voltar como saída");
        long back = ((CapacitorBlockEntity) level.getBlockEntity(floorAbs.above())).storedEnergy();
        helper.assertTrue(back == 12_345L, "a energia deveria voltar: " + back);
        helper.succeed();
    }
}
