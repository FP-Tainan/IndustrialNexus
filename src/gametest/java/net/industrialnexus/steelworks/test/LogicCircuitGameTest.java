package net.industrialnexus.steelworks.test;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.block.BundledConnectorBlock;
import net.industrialnexus.steelworks.block.LogicUnitBlock;
import net.industrialnexus.steelworks.block.RedstoneConnectorBlock;
import net.industrialnexus.steelworks.block.WorkbenchBlock;
import net.industrialnexus.steelworks.block.entity.BundledConnectorBlockEntity;
import net.industrialnexus.steelworks.block.entity.CircuitTableBlockEntity;
import net.industrialnexus.steelworks.block.entity.LogicUnitBlockEntity;
import net.industrialnexus.steelworks.block.entity.RedstoneConnectorBlockEntity;
import net.industrialnexus.steelworks.item.LogicCircuitItem;
import net.industrialnexus.steelworks.logic.LogicCircuit;
import net.industrialnexus.steelworks.logic.LogicCircuit.Instruction;
import net.industrialnexus.steelworks.logic.LogicCircuit.Operator;
import net.industrialnexus.steelworks.logic.LogicCircuit.Register;
import net.industrialnexus.steelworks.menu.CircuitTableMenu;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7y do Steelworks: o conector de interface (os 16 canais de uma vez), a unidade lógica com os circuitos e os
 * registros, o item que guarda os circuitos ao quebrar, e a bancada que monta e edita circuitos com energia.
 */
public class LogicCircuitGameTest {
    private static RedstoneConnectorBlockEntity connector(GameTestHelper helper, BlockPos rel, boolean output, DyeColor channel) {
        helper.setBlock(rel.below(), Blocks.STONE);
        helper.setBlock(rel, SWBlocks.CONNECTOR_REDSTONE.get().defaultBlockState().setValue(RedstoneConnectorBlock.FACING, Direction.DOWN)
                .setValue(RedstoneConnectorBlock.OUTPUT, output).setValue(RedstoneConnectorBlock.CHANNEL, channel));
        return helper.getBlockEntity(rel, RedstoneConnectorBlockEntity.class);
    }

    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos abs) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
    }

    /** Liga um conector de redstone ao de interface com o rolo, clicando como o jogador. */
    private static void wire(GameTestHelper helper, RedstoneConnectorBlockEntity a, BundledConnectorBlockEntity b) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack coil = new ItemStack(SWItems.WIRE_COILS.get(WireType.REDSTONE).get(), 4);
        click(helper, player, coil, a.getBlockPos());
        click(helper, player, coil, b.getBlockPos());
        helper.assertTrue(WireNetwork.get(helper.getLevel()).connected(a.point(), b.point()), "o rolo deveria ligar " + a.getBlockPos() + " ao conector de interface");
    }

    /** A unidade lógica em {@code rel} e o conector de interface em cima dela, preso nela. */
    private static BundledConnectorBlockEntity unitWithConnector(GameTestHelper helper, BlockPos rel) {
        helper.setBlock(rel, SWBlocks.LOGIC_UNIT.get().defaultBlockState());
        helper.setBlock(rel.above(), SWBlocks.CONNECTOR_BUNDLED.get().defaultBlockState().setValue(BundledConnectorBlock.FACING, Direction.DOWN));
        return helper.getBlockEntity(rel.above(), BundledConnectorBlockEntity.class);
    }

    /**
     * Verde-limão = E(branco, laranja); R0 = NÃO(branco); azul = COPIA(R0). Os circuitos rodam a cada mudança das
     * entradas, os registros valem dentro da passada, e o modelo mostra as placas postas.
     */
    @GameTest(maxTicks = 120)
    public void logicUnitRunsCircuits(GameTestHelper helper) {
        BlockPos unitPos = new BlockPos(4, 2, 4);
        BundledConnectorBlockEntity bundled = unitWithConnector(helper, unitPos);
        LogicUnitBlockEntity unit = helper.getBlockEntity(unitPos, LogicUnitBlockEntity.class);
        RedstoneConnectorBlockEntity white = connector(helper, new BlockPos(1, 2, 1), false, DyeColor.WHITE);
        RedstoneConnectorBlockEntity orange = connector(helper, new BlockPos(1, 2, 7), false, DyeColor.ORANGE);
        RedstoneConnectorBlockEntity lime = connector(helper, new BlockPos(7, 2, 1), true, DyeColor.LIME);
        RedstoneConnectorBlockEntity blue = connector(helper, new BlockPos(7, 2, 7), true, DyeColor.BLUE);
        for (RedstoneConnectorBlockEntity c : List.of(white, orange, lime, blue)) wire(helper, c, bundled);
        unit.inventory().setItem(0, LogicCircuitItem.build(Instruction.of(Operator.AND, Register.LIME, Register.WHITE, Register.ORANGE)));
        unit.inventory().setItem(1, LogicCircuitItem.build(Instruction.of(Operator.NOT, Register.R0, Register.WHITE)));
        unit.inventory().setItem(2, LogicCircuitItem.build(Instruction.of(Operator.SET, Register.BLUE, Register.R0)));
        helper.runAtTickTime(10, () -> {
            BlockState state = helper.getBlockState(unitPos);
            helper.assertTrue(state.getValue(LogicUnitBlock.BOARDS[0]) && state.getValue(LogicUnitBlock.BOARDS[2]) && !state.getValue(LogicUnitBlock.BOARDS[3]),
                    "o modelo deveria mostrar as três placas postas: " + state);
            helper.assertTrue(lime.output() == 0, "sem entradas, o E não deveria ligar: " + lime.output());
            helper.assertTrue(blue.output() == 15, "sem o branco, o registro (NÃO) deveria ligar o azul: " + blue.output());
            helper.setBlock(new BlockPos(0, 2, 1), Blocks.REDSTONE_BLOCK);
        });
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(lime.output() == 0, "só com o branco, o E não deveria ligar: " + lime.output());
            helper.assertTrue(blue.output() == 0, "com o branco, o azul deveria apagar: " + blue.output());
            helper.setBlock(new BlockPos(0, 2, 7), Blocks.REDSTONE_BLOCK);
        });
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(lime.output() == 15, "com o branco e o laranja, o E deveria ligar o verde-limão: " + lime.output());
            helper.setBlock(new BlockPos(0, 2, 1), Blocks.AIR);
        });
        helper.runAtTickTime(55, () -> {
            helper.assertTrue(lime.output() == 0, "sem o branco, o verde-limão deveria apagar: " + lime.output());
            helper.assertTrue(blue.output() == 15, "sem o branco, o azul deveria voltar: " + blue.output());
            unit.inventory().setItem(0, ItemStack.EMPTY);
            helper.assertFalse(helper.getBlockState(unitPos).getValue(LogicUnitBlock.BOARDS[0]), "tirada a placa, o modelo deveria escondê-la");
            helper.succeed();
        });
    }

    /** Quebrada, a unidade lógica cai com as instruções no item; posta de novo, os circuitos voltam às casas, em ordem. */
    @GameTest
    public void logicUnitKeepsCircuitsInTheItem(GameTestHelper helper) {
        BlockPos rel = new BlockPos(2, 2, 2);
        helper.setBlock(rel, SWBlocks.LOGIC_UNIT.get().defaultBlockState());
        LogicUnitBlockEntity unit = helper.getBlockEntity(rel, LogicUnitBlockEntity.class);
        Instruction first = Instruction.of(Operator.XOR, Register.RED, Register.WHITE, Register.R3);
        Instruction second = Instruction.of(Operator.NOT, Register.R3, Register.BLACK);
        unit.inventory().setItem(3, LogicCircuitItem.build(first));
        unit.inventory().setItem(7, LogicCircuitItem.build(second));
        BlockPos abs = helper.absolutePos(rel);
        List<ItemStack> drops = Block.getDrops(helper.getLevel().getBlockState(abs), helper.getLevel(), abs, unit, null, ItemStack.EMPTY);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().is(SWBlocks.LOGIC_UNIT.get().asItem()), "deveria cair só a unidade lógica: " + drops);
        ItemStack drop = drops.getFirst();
        helper.assertTrue(List.of(first, second).equals(drop.get(SWComponents.CIRCUIT_INSTRUCTIONS.get())),
                "o item deveria levar as duas instruções, em ordem: " + drop.get(SWComponents.CIRCUIT_INSTRUCTIONS.get()));
        BlockPos again = new BlockPos(5, 2, 2);
        helper.setBlock(again, SWBlocks.LOGIC_UNIT.get().defaultBlockState());
        LogicUnitBlockEntity placed = helper.getBlockEntity(again, LogicUnitBlockEntity.class);
        placed.applyComponentsFromItemStack(drop);
        helper.assertTrue(first.equals(placed.inventory().getItem(0).get(SWComponents.CIRCUIT_INSTRUCTION.get()))
                        && second.equals(placed.inventory().getItem(1).get(SWComponents.CIRCUIT_INSTRUCTION.get())),
                "posta de novo, os circuitos deveriam voltar nas primeiras casas");
        helper.succeed();
    }

    /**
     * A bancada: com energia e ingredientes, a saída mostra o circuito (com o nome); tirá-lo gasta 5.000 Flux, uma placa,
     * tantos tubos quanto a complexidade e a solda. Editar gasta só o circuito velho; sem energia, nada sai.
     */
    @GameTest
    public void circuitTableAssemblesAndEdits(GameTestHelper helper) {
        BlockPos master = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockState state = SWBlocks.CIRCUIT_TABLE.get().defaultBlockState().setValue(WorkbenchBlock.FACING, Direction.NORTH);
        helper.getLevel().setBlock(master, state, Block.UPDATE_ALL);
        BlockPos dummy = WorkbenchBlock.otherHalf(master, state);
        helper.getLevel().setBlock(dummy, state.setValue(WorkbenchBlock.DUMMY, true), Block.UPDATE_ALL);
        CircuitTableBlockEntity table = (CircuitTableBlockEntity) helper.getLevel().getBlockEntity(master);
        helper.assertTrue(table != null, "o mestre deveria ter a bancada");
        // a tomada fica atrás da outra metade (o lado para onde a mesa está virada)
        helper.assertTrue(CraftEnergyApi.NODE.find(helper.getLevel(), dummy, Direction.NORTH) != null, "atrás da outra metade deveria haver tomada");
        helper.assertTrue(CraftEnergyApi.NODE.find(helper.getLevel(), dummy, Direction.SOUTH) == null
                && CraftEnergyApi.NODE.find(helper.getLevel(), master, Direction.NORTH) == null, "só atrás da outra metade há tomada");
        table.energy().setStored(CircuitTableBlockEntity.CAPACITY);
        table.inventory().setItem(0, new ItemStack(SWItems.CIRCUIT_BOARD.get(), 2));
        table.inventory().setItem(1, new ItemStack(SWItems.ELECTRON_TUBE.get(), 4));
        table.inventory().setItem(2, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("industrialnexus", "wire_copper")), 4));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        CircuitTableMenu menu = new CircuitTableMenu(0, player.getInventory(), table);
        Instruction and = Instruction.of(Operator.AND, Register.LIME, Register.WHITE, Register.ORANGE);
        menu.receive(and, "Porta");
        ItemStack out = menu.getSlot(CircuitTableMenu.OUTPUT_SLOT).getItem();
        helper.assertTrue(and.equals(out.get(SWComponents.CIRCUIT_INSTRUCTION.get())) && "Porta".equals(out.getHoverName().getString()),
                "a saída deveria mostrar o circuito com o nome: " + out);
        menu.clicked(CircuitTableMenu.OUTPUT_SLOT, 0, ContainerInput.PICKUP, player);
        ItemStack taken = menu.getCarried();
        helper.assertTrue(and.equals(taken.get(SWComponents.CIRCUIT_INSTRUCTION.get())), "o circuito deveria ir para a mão: " + taken);
        // E: complexidade 2; solda = teto((2 + 2 + 1) / 2) = 3
        helper.assertTrue(table.inventory().getItem(0).getCount() == 1 && table.inventory().getItem(1).getCount() == 2
                        && table.inventory().getItem(2).getCount() == 1,
                "deveria gastar 1 placa, 2 tubos e 3 de solda: " + table.inventory().getItems());
        helper.assertTrue(table.energy().stored() == CircuitTableBlockEntity.CAPACITY - CircuitTableBlockEntity.ASSEMBLY_ENERGY,
                "deveria gastar 5.000 Flux: " + table.energy().stored());
        helper.assertTrue(menu.getSlot(CircuitTableMenu.OUTPUT_SLOT).getItem().isEmpty(), "sem solda bastante, não deveria sair outro");
        // editar: o circuito na casa de editar vira o novo; os ingredientes ficam
        menu.setCarried(ItemStack.EMPTY);
        table.inventory().setItem(CircuitTableBlockEntity.EDIT_SLOT, taken);
        Instruction edited = Instruction.of(Operator.AND, Register.BLUE, Register.WHITE, Register.R1);
        menu.receive(edited, "");
        menu.clicked(CircuitTableMenu.OUTPUT_SLOT, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(edited.equals(menu.getCarried().get(SWComponents.CIRCUIT_INSTRUCTION.get())) && !menu.getCarried().has(DataComponents.CUSTOM_NAME),
                "editado, deveria sair o circuito novo: " + menu.getCarried());
        helper.assertTrue(table.inventory().getItem(CircuitTableBlockEntity.EDIT_SLOT).isEmpty() && table.inventory().getItem(1).getCount() == 2,
                "editar deveria gastar só o circuito velho");
        table.energy().setStored(CircuitTableBlockEntity.ASSEMBLY_ENERGY - 1);
        table.inventory().setItem(2, table.inventory().getItem(2).copyWithCount(8));
        menu.receive(Instruction.of(Operator.NAND, Register.RED, Register.WHITE, Register.ORANGE), "");
        helper.assertTrue(menu.getSlot(CircuitTableMenu.OUTPUT_SLOT).getItem().isEmpty(), "sem 5.000 Flux, nada deveria sair");
        helper.succeed();
    }

    /** As contas dos operadores, os ingredientes de cada um e a instrução que não passa pelo codec com entradas a menos. */
    @GameTest
    public void instructionsAndIngredients(GameTestHelper helper) {
        boolean[][] pairs = {{false, false}, {false, true}, {true, false}, {true, true}};
        String expected = "XNOR 1001 IMPLY 1101 NIMPLY 0010 NOR 1000 NAND 1110";
        StringBuilder got = new StringBuilder();
        for (Operator operator : List.of(Operator.XNOR, Operator.IMPLY, Operator.NIMPLY, Operator.NOR, Operator.NAND)) {
            if (!got.isEmpty()) got.append(' ');
            got.append(operator.name()).append(' ');
            for (boolean[] pair : pairs) got.append(operator.apply(pair) ? '1' : '0');
        }
        helper.assertTrue(expected.contentEquals(got), "as contas deveriam ser " + expected + ": " + got);
        Instruction nand = Instruction.of(Operator.NAND, Register.RED, Register.WHITE, Register.ORANGE);
        Instruction xnor = Instruction.of(Operator.XNOR, Register.RED, Register.WHITE, Register.ORANGE);
        Instruction set = Instruction.of(Operator.SET, Register.R7, Register.BLACK);
        helper.assertTrue(nand.ingredientAmount(1) == 1 && nand.ingredientAmount(2) == 2 && xnor.ingredientAmount(1) == 5
                        && xnor.ingredientAmount(2) == 4 && set.ingredientAmount(1) == 0 && set.ingredientAmount(2) == 1,
                "os ingredientes deveriam seguir a complexidade do IE");
        helper.assertTrue(Instruction.CODEC.parse(JsonOps.INSTANCE, Instruction.CODEC.encodeStart(JsonOps.INSTANCE, xnor).getOrThrow())
                .result().filter(xnor::equals).isPresent(), "a instrução deveria ir e voltar pelo codec");
        helper.assertTrue(Instruction.CODEC.parse(JsonOps.INSTANCE,
                JsonParser.parseString("{\"operator\":\"and\",\"output\":\"red\",\"inputs\":[\"white\"]}")).isError(),
                "um E com uma entrada só não deveria passar");
        helper.succeed();
    }
}
