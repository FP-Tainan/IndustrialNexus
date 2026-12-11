package net.industrialnexus.steelworks.test;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.block.BundledConnectorBlock;
import net.industrialnexus.steelworks.block.MachineInterfaceBlock;
import net.industrialnexus.steelworks.block.RedstoneConnectorBlock;
import net.industrialnexus.steelworks.block.conveyor.ConveyorBlock;
import net.industrialnexus.steelworks.block.entity.BundledConnectorBlockEntity;
import net.industrialnexus.steelworks.block.entity.MachineInterfaceBlockEntity;
import net.industrialnexus.steelworks.block.entity.MachineInterfaceBlockEntity.Config;
import net.industrialnexus.steelworks.block.entity.MetalPressBlockEntity;
import net.industrialnexus.steelworks.block.entity.RedstoneConnectorBlockEntity;
import net.industrialnexus.steelworks.logic.MachineInterface;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7z do Steelworks: a interface de máquina presa na caixa de redstone da prensa de metal, com o conector de
 * interface em cima. Ela manda as condições nas cores escolhidas e passa uma cor da rede como sinal para a máquina.
 */
public class MachineInterfaceGameTest {
    private static final BlockPos ORIGIN = new BlockPos(2, 1, 2);
    /** A interface, encostada na engenharia de redstone da prensa (casa (1, 0, 0) da estrutura). */
    private static final BlockPos INTERFACE = ORIGIN.offset(1, 0, -1);

    private static BlockPos at(int x, int y, int z) {
        return ORIGIN.offset(x, y, z);
    }

    /** A prensa da planta do livro, formada, com energia cheia. */
    private static MetalPressBlockEntity press(GameTestHelper helper) {
        Direction front = helper.getAbsoluteDirection(Direction.SOUTH);
        for (int x = 0; x < 3; x++) helper.setBlock(at(x, 0, 0), x == 1 ? SWBlocks.RS_ENGINEERING.get() : SWBlocks.SCAFFOLDING.get("steel_scaffolding").get());
        for (int x : new int[]{0, 2}) {
            helper.setBlock(at(x, 1, 0), SWBlocks.CONVEYOR_BASIC.get().defaultBlockState().setValue(ConveyorBlock.FACING, front.getCounterClockWise()));
        }
        helper.setBlock(at(1, 1, 0), Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.DOWN));
        helper.setBlock(at(1, 2, 0), SWBlocks.HEAVY_ENGINEERING.get());
        if (!SWMultiblocks.METAL_PRESS.tryForm(helper.getLevel(), helper.absolutePos(at(1, 1, 0)), front)) helper.fail("a prensa deveria formar");
        MetalPressBlockEntity press = helper.getBlockEntity(at(1, 1, 0), MetalPressBlockEntity.class);
        press.setStoredEnergy(MetalPressBlockEntity.CAPACITY);
        return press;
    }

    /** A interface com a frente na caixa de redstone e o conector de interface em cima dela. */
    private static MachineInterfaceBlockEntity machineInterface(GameTestHelper helper) {
        helper.setBlock(INTERFACE, SWBlocks.MACHINE_INTERFACE.get().defaultBlockState()
                .setValue(MachineInterfaceBlock.FACING, helper.getAbsoluteDirection(Direction.SOUTH)));
        helper.setBlock(INTERFACE.above(), SWBlocks.CONNECTOR_BUNDLED.get().defaultBlockState().setValue(BundledConnectorBlock.FACING, Direction.DOWN));
        return helper.getBlockEntity(INTERFACE, MachineInterfaceBlockEntity.class);
    }

    private static RedstoneConnectorBlockEntity connector(GameTestHelper helper, BlockPos rel, boolean output, DyeColor channel) {
        helper.setBlock(rel.below(), Blocks.STONE);
        helper.setBlock(rel, SWBlocks.CONNECTOR_REDSTONE.get().defaultBlockState().setValue(RedstoneConnectorBlock.FACING, Direction.DOWN)
                .setValue(RedstoneConnectorBlock.OUTPUT, output).setValue(RedstoneConnectorBlock.CHANNEL, channel));
        return helper.getBlockEntity(rel, RedstoneConnectorBlockEntity.class);
    }

    private static void wire(GameTestHelper helper, RedstoneConnectorBlockEntity a, BundledConnectorBlockEntity b) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack coil = new ItemStack(SWItems.WIRE_COILS.get(WireType.REDSTONE).get(), 4);
        for (BlockPos abs : new BlockPos[]{a.getBlockPos(), b.getBlockPos()}) {
            player.setItemInHand(InteractionHand.MAIN_HAND, coil);
            player.gameMode.useItemOn(player, helper.getLevel(), coil, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        }
        helper.assertTrue(WireNetwork.get(helper.getLevel()).connected(a.point(), b.point()), "o rolo deveria ligar " + a.getBlockPos() + " ao conector de interface");
    }

    /**
     * Prensa parada com energia cheia: "Máquina Ativa: Não" sai 15 no vermelho; "Energia Armazenada: Saída de
     * Comparador" sai 15 no verde-limão, e 8 com metade.
     */
    @GameTest(maxTicks = 80)
    public void sendsConditionsByColor(GameTestHelper helper) {
        MetalPressBlockEntity press = press(helper);
        MachineInterfaceBlockEntity machineInterface = machineInterface(helper);
        BundledConnectorBlockEntity bundled = helper.getBlockEntity(INTERFACE.above(), BundledConnectorBlockEntity.class);
        RedstoneConnectorBlockEntity red = connector(helper, new BlockPos(6, 1, 0), true, DyeColor.RED);
        RedstoneConnectorBlockEntity lime = connector(helper, new BlockPos(0, 1, 0), true, DyeColor.LIME);
        wire(helper, red, bundled);
        wire(helper, lime, bundled);
        List<MachineInterface.Check> checks = machineInterface.checks();
        helper.assertTrue(checks.size() == 3 && checks.get(0).key().equals(MachineInterface.ACTIVE) && checks.get(2).key().equals(MachineInterface.ENERGY),
                "a prensa deveria oferecer ligada, entrada e energia: " + checks.stream().map(MachineInterface.Check::key).toList());
        machineInterface.configure("config_0", new Config(0, 1, DyeColor.RED).encode());
        machineInterface.configure("config_1", new Config(2, 0, DyeColor.LIME).encode());
        helper.assertTrue(machineInterface.configurations().size() == 2, "deveriam ficar duas condições: " + machineInterface.configurations());
        helper.runAtTickTime(10, () -> {
            helper.assertTrue(red.output() == 15, "parada, \"Máquina Ativa: Não\" deveria mandar 15 no vermelho: " + red.output());
            helper.assertTrue(lime.output() == 15, "com energia cheia, o comparador deveria mandar 15 no verde-limão: " + lime.output());
            press.setStoredEnergy(MetalPressBlockEntity.CAPACITY / 2);
        });
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(lime.output() == 8, "com metade da energia, o comparador deveria mandar 8: " + lime.output());
            machineInterface.configure("delete_0", 0);
        });
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(red.output() == 0, "tirada a condição, o vermelho deveria apagar: " + red.output());
            helper.assertTrue(machineInterface.configurations().equals(List.of(new Config(2, 0, DyeColor.LIME))), "deveria sobrar a da energia");
            helper.succeed();
        });
    }

    /** A cor de controle da rede passa como sinal forte para a caixa de redstone da máquina, e só pela frente. */
    @GameTest(maxTicks = 60)
    public void passesControlSignalToMachine(GameTestHelper helper) {
        press(helper);
        MachineInterfaceBlockEntity machineInterface = machineInterface(helper);
        BundledConnectorBlockEntity bundled = helper.getBlockEntity(INTERFACE.above(), BundledConnectorBlockEntity.class);
        RedstoneConnectorBlockEntity input = connector(helper, new BlockPos(6, 1, 0), false, DyeColor.ORANGE);
        wire(helper, input, bundled);
        machineInterface.configure("input_color", DyeColor.ORANGE.getId());
        BlockPos port = helper.absolutePos(at(1, 0, 0));
        helper.runAtTickTime(5, () -> {
            helper.assertFalse(helper.getLevel().hasNeighborSignal(port), "sem sinal laranja, a caixa da prensa não deveria ter sinal");
            // do lado de fora: no caminho do fio, o bloco arrebentaria o fio (como no IE)
            helper.setBlock(new BlockPos(7, 1, 0), Blocks.REDSTONE_BLOCK);
        });
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(helper.getLevel().hasNeighborSignal(port), "com o laranja na rede, a caixa da prensa deveria receber o sinal");
            BlockPos side = helper.absolutePos(INTERFACE).relative(helper.getAbsoluteDirection(Direction.WEST));
            helper.assertTrue(helper.getLevel().getSignal(helper.absolutePos(INTERFACE), helper.getAbsoluteDirection(Direction.EAST)) == 0,
                    "pelos lados a interface não deveria mandar sinal (" + side + ")");
            helper.setBlock(new BlockPos(7, 1, 0), Blocks.AIR);
        });
        helper.runAtTickTime(35, () -> {
            helper.assertFalse(helper.getLevel().hasNeighborSignal(port), "tirado o bloco de redstone, o sinal deveria sumir");
            helper.succeed();
        });
    }

    /** Fora da caixa de redstone (ou sem máquina), a interface não acha verificações e as condições somem, como no IE. */
    @GameTest(maxTicks = 20)
    public void forgetsConditionsWithoutMachine(GameTestHelper helper) {
        press(helper);
        BlockPos beside = at(0, 0, -1);
        helper.setBlock(beside, SWBlocks.MACHINE_INTERFACE.get().defaultBlockState()
                .setValue(MachineInterfaceBlock.FACING, helper.getAbsoluteDirection(Direction.SOUTH)));
        MachineInterfaceBlockEntity wrongPart = helper.getBlockEntity(beside, MachineInterfaceBlockEntity.class);
        helper.assertTrue(wrongPart.checks().isEmpty(), "num andaime da prensa (fora da caixa de redstone) não deveria haver verificações");
        MachineInterfaceBlockEntity machineInterface = machineInterface(helper);
        machineInterface.configure("config_0", new Config(2, 0, DyeColor.LIME).encode());
        machineInterface.configure("config_5", new Config(2, 0, DyeColor.RED).encode());
        helper.assertTrue(machineInterface.configurations().size() == 1, "uma linha fora de ordem não deveria entrar");
        helper.runAtTickTime(3, () -> {
            helper.assertTrue(machineInterface.configurations().size() == 1, "com a prensa na frente, a condição deveria ficar");
            helper.setBlock(at(0, 0, 0), Blocks.AIR);
        });
        helper.runAtTickTime(10, () -> {
            helper.assertTrue(machineInterface.configurations().isEmpty(), "desmontada a prensa, as condições deveriam sumir: " + machineInterface.configurations());
            helper.succeed();
        });
    }

    /** As condições: sim e não, o comparador arredondando para cima, os limiares e o número que vai no pacote. */
    @GameTest
    public void optionsAndEncoding(GameTestHelper helper) {
        helper.assertTrue(MachineInterface.Option.YES.signal(1) == 15 && MachineInterface.Option.NO.signal(1) == 0 && MachineInterface.Option.NO.signal(0) == 15,
                "sim e não deveriam seguir a máquina");
        helper.assertTrue(MachineInterface.Option.COMPARATOR.signal(0.01) == 1 && MachineInterface.Option.COMPARATOR.signal(0.5) == 8
                && MachineInterface.Option.COMPARATOR.signal(1.0) == 15, "o comparador deveria arredondar para cima");
        helper.assertTrue(MachineInterface.Option.QUARTER.signal(0.25) == 0 && MachineInterface.Option.QUARTER.signal(0.26) == 15
                && MachineInterface.Option.FULL.signal(0.99) == 0 && MachineInterface.Option.FULL.signal(1.0) == 15
                && MachineInterface.Option.EMPTY.signal(0.0) == 15 && MachineInterface.Option.EMPTY.signal(0.01) == 0,
                "os limiares deveriam ser os do IE (mais que 25%, 50%, 75%; 100% inclusive)");
        Config config = new Config(6, 5, DyeColor.BLACK);
        helper.assertTrue(Config.decode(config.encode()).equals(config), "a linha deveria ir e voltar pelo número do pacote");
        helper.succeed();
    }
}
