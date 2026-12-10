package net.industrialnexus.steelworks.test;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.nexus.GuideStructures;
import net.industrialnexus.steelworks.block.entity.CrusherBlockEntity;
import net.industrialnexus.steelworks.multiblock.StoneMultiblock;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Britador: a planta do livro forma com o martelo, mói com energia e manda o pó para o baú da frente, puxa o que cai no
 * funil, para com redstone (e a chave de fenda inverte), fere quem cai nos tambores e desmonta de volta nos blocos.
 */
public class CrusherGameTest {
    /** Casa da arena onde fica a casa (0, 0, 0) do molde; com a frente para o sul o molde soma direto. */
    private static final BlockPos ORIGIN = new BlockPos(1, 1, 1);
    private static final Direction FACING = Direction.SOUTH;
    private static final StoneMultiblock STRUCTURE = SWMultiblocks.CRUSHER;

    private static BlockPos at(int x, int y, int z) {
        return ORIGIN.offset(x, y, z);
    }

    private static BlockPos at(BlockPos local) {
        return at(local.getX(), local.getY(), local.getZ());
    }

    private static Item item(String path) {
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("industrialnexus", path));
    }

    /** Monta a planta do livro letra por letra. */
    private static void build(GameTestHelper helper) {
        GuideStructures.Structure structure = GuideStructures.ALL.get("crusher");
        for (int y = 0; y < structure.sizeY(); y++) {
            for (int z = 0; z < structure.sizeZ(); z++) {
                for (int x = 0; x < structure.sizeX(); x++) {
                    String state = structure.at(x, y, z);
                    if (state == null) continue;
                    try {
                        helper.setBlock(at(x, y, z), BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, state, false).blockState());
                    } catch (CommandSyntaxException error) {
                        helper.fail("estado de bloco que não se lê na planta do britador: " + state);
                    }
                }
            }
        }
    }

    private static CrusherBlockEntity form(GameTestHelper helper, boolean charged) {
        build(helper);
        if (!STRUCTURE.tryForm(helper.getLevel(), helper.absolutePos(at(2, 1, 2)), FACING)) {
            helper.fail("a planta do livro deveria formar o britador com o martelo na cerca do meio da frente");
        }
        CrusherBlockEntity crusher = helper.getBlockEntity(at(2, 1, 1), CrusherBlockEntity.class);
        if (charged) crusher.setStoredEnergy(CrusherBlockEntity.CAPACITY);
        return crusher;
    }

    private static ChestBlockEntity chestAtOutput(GameTestHelper helper) {
        helper.setBlock(at(CrusherBlockEntity.OUTPUT), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(at(CrusherBlockEntity.OUTPUT), ChestBlockEntity.class);
    }

    private static int count(ChestBlockEntity chest, Item item) {
        int found = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) if (chest.getItem(i).is(item)) found += chest.getItem(i).getCount();
        return found;
    }

    /** As 42 casas viram o britador; quebrar um funil formado devolve o funil, e as cercas voltam ligadas. */
    @GameTest(maxTicks = 20)
    public void guideBlueprintForms(GameTestHelper helper) {
        form(helper, false);
        StoneMultiblockGameTest.expectFormed(helper, STRUCTURE, helper.absolutePos(at(2, 1, 1)), FACING);
        helper.getLevel().destroyBlock(helper.absolutePos(at(2, 2, 0)), true);
        helper.assertItemEntityPresent(Items.HOPPER, at(2, 2, 0), 2.0);
        if (!helper.getBlockState(at(2, 0, 2)).is(SWBlocks.LIGHT_ENGINEERING.get())) helper.fail("o bloco de engenharia leve deveria voltar");
        if (!helper.getBlockState(at(0, 1, 2)).is(SWBlocks.RS_ENGINEERING.get())) helper.fail("a caixa de redstone deveria voltar");
        var fence = helper.getBlockState(at(2, 1, 2));
        if (!fence.is(SWBlocks.STEEL_FENCE.get()) || !fence.getValue(FenceBlock.EAST) || !fence.getValue(FenceBlock.WEST)) {
            helper.fail("a cerca da frente deveria voltar ligada às vizinhas: " + fence);
        }
        helper.succeed();
    }

    /** Um minério de ferro pelos canos, com energia: dois pós de ferro no baú da frente em 50 ticks, gastando 6.000 Flux. */
    @GameTest(maxTicks = 120)
    public void crushesOreIntoTheChest(GameTestHelper helper) {
        CrusherBlockEntity crusher = form(helper, true);
        ChestBlockEntity chest = chestAtOutput(helper);
        Storage<ItemVariant> pipe = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(1, 2, 1)), Direction.UP);
        if (pipe == null) helper.fail("o funil formado deveria aceitar canos");
        if (ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(2, 0, 2)), Direction.SOUTH) != null) {
            helper.fail("só as casas do funil deveriam aceitar canos");
        }
        try (Transaction transaction = Transaction.openOuter()) {
            if (pipe.insert(ItemVariant.of(Items.STONE_BUTTON), 1, transaction) != 0) helper.fail("botão não tem receita e não deveria entrar");
            if (pipe.insert(ItemVariant.of(Items.IRON_ORE), 1, transaction) != 1) helper.fail("o minério de ferro deveria entrar");
            transaction.commit();
        }
        helper.succeedWhen(() -> {
            if (count(chest, item("dust_iron")) != 2) helper.fail("deveriam sair 2 pós de ferro no baú");
            long spent = CrusherBlockEntity.CAPACITY - crusher.storedEnergy();
            if (spent != 600_000L) helper.fail("deveria gastar 6.000 Flux (600.000 CW·tick), gastou " + spent);
            if (!crusher.queue().isEmpty()) helper.fail("a fila deveria esvaziar");
        });
    }

    /** O que cai no funil de cima entra na fila; sem energia, nada anda e a máquina fica parada. */
    @GameTest(maxTicks = 60)
    public void thrownItemsQueueWithoutEnergy(GameTestHelper helper) {
        CrusherBlockEntity crusher = form(helper, false);
        Vec3 top = helper.absoluteVec(new Vec3(ORIGIN.getX() + 2.5, ORIGIN.getY() + 2.9, ORIGIN.getZ() + 1.5));
        ItemEntity thrown = new ItemEntity(helper.getLevel(), top.x, top.y, top.z, new ItemStack(Items.RAW_IRON, 3));
        thrown.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(thrown);
        helper.runAfterDelay(40, () -> {
            if (thrown.isAlive()) helper.fail("o ferro bruto deveria ter caído no funil e sumido");
            if (crusher.queue().size() != 1 || crusher.queue().getFirst().input().getCount() != 3) {
                helper.fail("os três ferros brutos deveriam virar um lote de 3 na fila: " + crusher.queue().size());
            }
            if (crusher.queue().getFirst().tick() != 0) helper.fail("sem energia o lote não deveria andar");
            if (crusher.working()) helper.fail("sem energia não deveria trabalhar");
            helper.succeed();
        });
    }

    /** Sinal na caixa de redstone desliga; a chave de fenda inverte e aí só trabalha com sinal. */
    @GameTest(maxTicks = 40)
    public void redstoneTurnsItOff(GameTestHelper helper) {
        CrusherBlockEntity crusher = form(helper, true);
        crusher.accept(new ItemStack(Items.COBBLESTONE, 4));
        helper.setBlock(at(-1, 1, 2), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(5, () -> {
            if (crusher.working() || crusher.queue().getFirst().tick() != 0) helper.fail("com sinal não deveria trabalhar");
            crusher.toggleRedstone();
            helper.runAfterDelay(5, () -> {
                if (!crusher.working()) helper.fail("invertido, com sinal deveria trabalhar");
                helper.setBlock(at(-1, 1, 2), Blocks.AIR);
                helper.runAfterDelay(3, () -> {
                    if (crusher.working()) helper.fail("invertido, sem sinal deveria parar");
                    helper.succeed();
                });
            });
        });
    }

    /** O porco que cai nos tambores apanha, e cada golpe gasta 80 Flux. */
    @GameTest(maxTicks = 40)
    public void drumsHurtMobs(GameTestHelper helper) {
        CrusherBlockEntity crusher = form(helper, true);
        var pig = helper.spawn(EntityTypes.PIG, new Vec3(ORIGIN.getX() + 2.5, ORIGIN.getY() + 1.8, ORIGIN.getZ() + 1.5));
        float health = pig.getHealth();
        helper.succeedWhen(() -> {
            if (pig.getHealth() >= health && pig.isAlive()) helper.fail("o porco deveria apanhar dos tambores");
            if (crusher.storedEnergy() > CrusherBlockEntity.CAPACITY - 8_000L) helper.fail("cada golpe deveria gastar 8.000 CW·tick");
        });
    }

    /** A energia só entra por cima da casa (4, 1, 1), na tensão baixa. */
    @GameTest(maxTicks = 10)
    public void energyOnlyFromTheTopOfTheRightSide(GameTestHelper helper) {
        form(helper, false);
        if (CraftEnergyApi.NODE.find(helper.getLevel(), helper.absolutePos(at(4, 1, 1)), Direction.UP) == null) {
            helper.fail("por cima da engenharia leve do meio da direita deveria entrar energia");
        }
        if (CraftEnergyApi.NODE.find(helper.getLevel(), helper.absolutePos(at(4, 1, 1)), Direction.EAST) != null
                || CraftEnergyApi.NODE.find(helper.getLevel(), helper.absolutePos(at(2, 1, 1)), Direction.UP) != null) {
            helper.fail("energia só por cima da casa (4, 1, 1)");
        }
        helper.succeed();
    }
}
