package net.industrialnexus.steelworks.test;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.nexus.GuideStructures;
import net.industrialnexus.steelworks.block.BundledConnectorBlock;
import net.industrialnexus.steelworks.block.RedstoneConnectorBlock;
import net.industrialnexus.steelworks.block.entity.BundledConnectorBlockEntity;
import net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity;
import net.industrialnexus.steelworks.block.entity.RedstoneConnectorBlockEntity;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7aa do Steelworks: a torre de rádio. A arena {@code torre} (12×20×9, só ar) cabe duas torres lado a lado
 * (5×19×6, montadas pela planta do livro), com os conectores na frente. Uma manda o vermelho e a outra ouve; mudar a
 * frequência ou cortar a energia cala; a tomada de controle troca a frequência pela salva na cor.
 */
public class RadioTowerGameTest {
    private static final String ARENA = "industrialnexus-test:torre";
    private static final BlockPos LEFT = new BlockPos(0, 0, 0), RIGHT = new BlockPos(7, 0, 0);

    /** A torre da planta do livro em {@code origin}, formada pelo martelo, com energia cheia. */
    private static RadioTowerBlockEntity tower(GameTestHelper helper, BlockPos origin) {
        GuideStructures.Structure plan = GuideStructures.ALL.get("radio_tower");
        for (int y = 0; y < plan.sizeY(); y++) {
            for (int z = 0; z < plan.sizeZ(); z++) {
                for (int x = 0; x < plan.sizeX(); x++) {
                    String state = plan.at(x, y, z);
                    if (state == null) continue;
                    try {
                        helper.setBlock(origin.offset(x, y, z), BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, state, false).blockState());
                    } catch (CommandSyntaxException error) {
                        helper.fail("estado que não se lê na planta da torre: " + state);
                    }
                }
            }
        }
        Direction front = helper.getAbsoluteDirection(Direction.SOUTH);
        if (!SWMultiblocks.RADIO_TOWER.tryForm(helper.getLevel(), helper.absolutePos(origin.offset(RadioTowerBlockEntity.TRIGGER)), front)) {
            helper.fail("a planta do livro deveria formar a torre de rádio");
        }
        RadioTowerBlockEntity tower = helper.getBlockEntity(origin.offset(RadioTowerBlockEntity.MASTER), RadioTowerBlockEntity.class);
        tower.setStoredEnergy(RadioTowerBlockEntity.CAPACITY);
        return tower;
    }

    /** Um conector de interface em cima da tomada {@code port} da torre em {@code origin}. */
    private static BundledConnectorBlockEntity port(GameTestHelper helper, BlockPos origin, BlockPos port) {
        BlockPos at = origin.offset(port).above();
        helper.setBlock(at, SWBlocks.CONNECTOR_BUNDLED.get().defaultBlockState().setValue(BundledConnectorBlock.FACING, Direction.DOWN));
        return helper.getBlockEntity(at, BundledConnectorBlockEntity.class);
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
        helper.assertTrue(WireNetwork.get(helper.getLevel()).connected(a.point(), b.point()), "o rolo deveria ligar " + a.getBlockPos() + " à tomada da torre");
    }

    /**
     * O vermelho que entra na torre da esquerda sai na da direita. Em outra frequência a da direita não ouve; de volta,
     * ouve; sem energia na da esquerda, cala de novo.
     */
    @GameTest(structure = ARENA, maxTicks = 120)
    public void towersTalkOnSameFrequency(GameTestHelper helper) {
        RadioTowerBlockEntity sender = tower(helper, LEFT);
        RadioTowerBlockEntity receiver = tower(helper, RIGHT);
        RedstoneConnectorBlockEntity input = connector(helper, new BlockPos(1, 1, 8), false, DyeColor.RED);
        RedstoneConnectorBlockEntity output = connector(helper, new BlockPos(9, 1, 8), true, DyeColor.RED);
        wire(helper, input, port(helper, LEFT, RadioTowerBlockEntity.IO));
        wire(helper, output, port(helper, RIGHT, RadioTowerBlockEntity.IO));
        helper.runAtTickTime(5, () -> {
            helper.assertTrue(sender.isActive() && receiver.isActive(), "com energia, as duas torres deveriam estar ligadas");
            helper.assertTrue(sender.rangeInChunks() >= 16, "o alcance deveria ter sido calculado: " + sender.rangeInChunks());
            helper.assertTrue(output.output() == 0, "sem sinal, a saída deveria estar apagada: " + output.output());
            // do lado de fora: no caminho do fio, o bloco arrebentaria o fio
            helper.setBlock(new BlockPos(0, 1, 8), Blocks.REDSTONE_BLOCK);
        });
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(output.output() == 15, "o vermelho deveria chegar pela outra torre: " + output.output());
            receiver.menuButton(200);
        });
        helper.runAtTickTime(35, () -> {
            helper.assertTrue(output.output() == 0, "em 200 kHz a torre da direita não deveria ouvir a de 142: " + output.output());
            receiver.menuButton(RadioTowerBlockEntity.DEFAULT_FREQUENCY);
        });
        helper.runAtTickTime(50, () -> {
            helper.assertTrue(output.output() == 15, "de volta a 142 kHz, deveria ouvir de novo: " + output.output());
            sender.setStoredEnergy(0);
        });
        helper.runAtTickTime(65, () -> {
            helper.assertFalse(sender.isActive(), "sem energia, a torre da esquerda deveria desligar");
            helper.assertTrue(output.output() == 0, "com a da esquerda desligada, a saída deveria apagar: " + output.output());
            helper.succeed();
        });
    }

    /**
     * A tomada de controle: o laranja chegando nela troca a frequência pela salva no laranja. A energia entra só por
     * cima da engenharia leve da frente.
     */
    @GameTest(structure = ARENA, maxTicks = 60)
    public void controlPortPicksSavedFrequency(GameTestHelper helper) {
        RadioTowerBlockEntity tower = tower(helper, LEFT);
        tower.menuButton(200);
        tower.menuButton(RadioTowerBlockEntity.SAVE_BUTTON + DyeColor.ORANGE.getId());
        tower.menuButton(RadioTowerBlockEntity.DEFAULT_FREQUENCY);
        helper.assertTrue(tower.savedFrequencies()[DyeColor.ORANGE.getId()] == 200 && tower.frequency() == RadioTowerBlockEntity.DEFAULT_FREQUENCY,
                "o laranja deveria guardar 200 e a torre voltar a 142");
        helper.assertFalse(tower.menuButton(500), "frequência fora da régua não deveria valer");
        BlockPos energy = helper.absolutePos(LEFT.offset(RadioTowerBlockEntity.ENERGY));
        helper.assertTrue(CraftEnergyApi.NODE.find(helper.getLevel(), energy, Direction.UP) == tower.energy(), "a energia deveria entrar por cima da tomada");
        helper.assertTrue(CraftEnergyApi.NODE.find(helper.getLevel(), energy, helper.getAbsoluteDirection(Direction.SOUTH)) == null,
                "pela frente da tomada não deveria entrar energia");
        RedstoneConnectorBlockEntity control = connector(helper, new BlockPos(4, 1, 8), false, DyeColor.ORANGE);
        wire(helper, control, port(helper, LEFT, RadioTowerBlockEntity.CONTROL));
        helper.runAtTickTime(5, () -> helper.setBlock(new BlockPos(5, 1, 8), Blocks.REDSTONE_BLOCK));
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(tower.frequency() == 200, "o laranja na tomada de controle deveria pôr a torre em 200 kHz: " + tower.frequency());
            helper.succeed();
        });
    }

    /** O alcance pelo relevo: campo aberto dá 1024 chunks; metade das colunas mais altas, perto de 527; tudo alto, 16. */
    @GameTest
    public void rangeFollowsTerrain(GameTestHelper helper) {
        helper.assertTrue(RadioTowerBlockEntity.rangeFor(0) == 1024, "em campo aberto o alcance deveria ser 1024: " + RadioTowerBlockEntity.rangeFor(0));
        helper.assertTrue(RadioTowerBlockEntity.rangeFor(1536) == 527, "com 1536 colunas mais altas, 527: " + RadioTowerBlockEntity.rangeFor(1536));
        helper.assertTrue(RadioTowerBlockEntity.rangeFor(81 * 256) == 16, "cercada, o mínimo de 16: " + RadioTowerBlockEntity.rangeFor(81 * 256));
        helper.succeed();
    }
}
