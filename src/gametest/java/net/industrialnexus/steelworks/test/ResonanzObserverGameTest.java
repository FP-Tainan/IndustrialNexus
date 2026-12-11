package net.industrialnexus.steelworks.test;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.nexus.GuideStructures;
import net.industrialnexus.steelworks.block.ResonanzNote;
import net.industrialnexus.steelworks.block.entity.ResonanzObserverBlockEntity;
import net.industrialnexus.steelworks.block.entity.ResonanzTickets;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.Ticket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.TicketStorage;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

/**
 * Fatia 7t do Steelworks: o observador ressonante (o {@code chunk_loader} do IE). Os chunks que ele segura vão por
 * observador ({@link ResonanzTickets#holds}): o raio de 32 blocos alcança as arenas vizinhas, e os observadores delas
 * também seguram os mesmos chunks.
 */
public class ResonanzObserverGameTest {
    private static final BlockPos ORIGIN = new BlockPos(2, 1, 2);
    private static final BlockPos TRIGGER = new BlockPos(1, 1, 2);

    private static Direction front(GameTestHelper helper) {
        return helper.getAbsoluteDirection(Direction.SOUTH);
    }

    private static BlockPos at(BlockPos origin, BlockPos local) {
        return origin.offset(local);
    }

    private static ResonanzObserverBlockEntity form(GameTestHelper helper, BlockPos origin) {
        GuideStructures.Structure structure = GuideStructures.ALL.get("resonanz_observer");
        for (int y = 0; y < structure.sizeY(); y++) {
            for (int z = 0; z < structure.sizeZ(); z++) {
                for (int x = 0; x < structure.sizeX(); x++) {
                    String state = structure.at(x, y, z);
                    if (state == null) continue;
                    try {
                        helper.setBlock(origin.offset(x, y, z), BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, state, false).blockState());
                    } catch (CommandSyntaxException error) {
                        helper.fail("estado de bloco que não se lê na planta do observador: " + state);
                    }
                }
            }
        }
        if (!SWMultiblocks.RESONANZ_OBSERVER.tryForm(helper.getLevel(), helper.absolutePos(at(origin, TRIGGER)), front(helper))) {
            helper.fail("a planta do livro deveria formar o observador com o martelo no painel da frente");
        }
        return helper.getBlockEntity(at(origin, ResonanzObserverBlockEntity.MASTER), ResonanzObserverBlockEntity.class);
    }

    private static ResonanzObserverBlockEntity form(GameTestHelper helper) {
        return form(helper, ORIGIN);
    }

    private static boolean ticketAt(ServerLevel level, ChunkPos chunk) {
        for (Ticket ticket : level.getDataStorage().computeIfAbsent(TicketStorage.TYPE).getTickets(chunk.pack())) {
            if (ticket.getType() == ResonanzTickets.TYPE) return true;
        }
        return false;
    }

    private static boolean holdsAll(ServerLevel level, ResonanzObserverBlockEntity observer) {
        for (ChunkPos chunk : ResonanzObserverBlockEntity.chunks(observer.getBlockPos())) {
            if (!ResonanzTickets.holds(level, observer.getBlockPos(), chunk)) return false;
        }
        return true;
    }

    private static boolean holdsAny(ServerLevel level, ResonanzObserverBlockEntity observer) {
        for (ChunkPos chunk : ResonanzObserverBlockEntity.chunks(observer.getBlockPos())) {
            if (ResonanzTickets.holds(level, observer.getBlockPos(), chunk)) return true;
        }
        return false;
    }

    /**
     * O painel forma; a energia entra só pela face de fora da engenharia leve de um lado e o papel só pela do outro,
     * só papel e sem sair. Os chunks vão de x − 32 até o anterior ao de x + 32, como no IE.
     */
    @GameTest(maxTicks = 5)
    public void observerFormsWithItsPorts(GameTestHelper helper) {
        ResonanzObserverBlockEntity observer = form(helper);
        Direction front = front(helper);
        ServerLevel level = helper.getLevel();
        BlockPos energy = helper.absolutePos(at(ORIGIN, ResonanzObserverBlockEntity.ENERGY));
        helper.assertTrue(CraftEnergyApi.NODE.find(level, energy, front.getCounterClockWise()) != null, "energia pela face de fora");
        helper.assertTrue(CraftEnergyApi.NODE.find(level, energy, front) == null, "energia pela frente da tomada");
        BlockPos paperPort = helper.absolutePos(at(ORIGIN, ResonanzObserverBlockEntity.PAPER_INPUT));
        helper.assertTrue(ItemStorage.SIDED.find(level, paperPort, front.getCounterClockWise()) == null, "papel pelo lado da energia");
        Storage<ItemVariant> paper = ItemStorage.SIDED.find(level, paperPort, front.getClockWise());
        helper.assertTrue(paper != null, "papel pela face de fora do outro lado");
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertValueEqual(paper.insert(ItemVariant.of(Items.STONE), 1, transaction), 0L, "pedra não entra");
            helper.assertValueEqual(paper.insert(ItemVariant.of(Items.PAPER), 3, transaction), 3L, "papel entra");
            transaction.commit();
        }
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertValueEqual(paper.extract(ItemVariant.of(Items.PAPER), 1, transaction), 0L, "papel não sai");
        }
        helper.assertValueEqual(observer.inventory().getItem(0).getCount(), 3, "as folhas na casa");
        BlockPos master = observer.getBlockPos();
        List<ChunkPos> chunks = ResonanzObserverBlockEntity.chunks(master);
        int minX = (master.getX() - 32) >> 4, maxX = (master.getX() + 32) >> 4;
        helper.assertValueEqual(chunks.size(), (maxX - minX) * (((master.getZ() + 32) >> 4) - ((master.getZ() - 32) >> 4)), "chunks do raio");
        helper.assertTrue(chunks.contains(new ChunkPos(minX, master.getZ() >> 4)), "o primeiro chunk entra");
        helper.assertTrue(!chunks.contains(new ChunkPos(maxX, master.getZ() >> 4)), "o último chunk fica de fora, como no IE");
        helper.succeed();
    }

    /**
     * Com energia e papel, queima uma folha, conta 60 segundos e segura os chunks; os 128 Flux saem uma vez só, na
     * troca da folha.
     */
    @GameTest(maxTicks = 20)
    public void observerBurnsPaperAndHoldsChunks(GameTestHelper helper) {
        ResonanzObserverBlockEntity observer = form(helper);
        ServerLevel level = helper.getLevel();
        observer.setStoredEnergy(ResonanzObserverBlockEntity.CAPACITY);
        observer.inventory().setItem(0, new ItemStack(Items.PAPER, 2));
        helper.runAfterDelay(10, () -> {
            helper.assertValueEqual(observer.inventory().getItem(0).getCount(), 1, "uma folha queimada");
            helper.assertTrue(observer.refreshTimer() > ResonanzObserverBlockEntity.PAPER_TICKS - 12
                    && observer.refreshTimer() < ResonanzObserverBlockEntity.PAPER_TICKS, "a folha contando: " + observer.refreshTimer());
            helper.assertValueEqual(observer.storedEnergy(), ResonanzObserverBlockEntity.CAPACITY - Voltages.energy(128), "só os 128 da troca");
            helper.assertTrue(observer.working(), "trabalhando");
            helper.assertTrue(holdsAll(level, observer), "segura os chunks do raio");
            helper.assertTrue(ticketAt(level, ChunkPos.containing(observer.getBlockPos())), "tíquete no chunk do mestre");
            helper.succeed();
        });
    }

    /** Sem papel, ou com menos de 128 Flux, não liga nem segura nada; com papel e sem energia, o papel fica. */
    @GameTest(maxTicks = 20)
    public void observerNeedsPaperAndPower(GameTestHelper helper) {
        ResonanzObserverBlockEntity observer = form(helper);
        ServerLevel level = helper.getLevel();
        observer.setStoredEnergy(ResonanzObserverBlockEntity.CAPACITY);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(!observer.working(), "sem papel não liga");
            helper.assertValueEqual(observer.refreshTimer(), 0, "sem papel não conta");
            helper.assertTrue(!holdsAny(level, observer), "sem papel não segura chunk");
            observer.setStoredEnergy(Voltages.energy(127));
            observer.inventory().setItem(0, new ItemStack(Items.PAPER));
        });
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(!observer.working(), "com 127 Flux não liga");
            helper.assertValueEqual(observer.inventory().getItem(0).getCount(), 1, "o papel fica");
            helper.assertValueEqual(observer.storedEnergy(), Voltages.energy(127), "a energia fica");
            helper.succeed();
        });
    }

    /**
     * O sinal no canto de cerca da frente (o {@code REDSTONE_POS} do IE) desliga: zera a folha e solta os chunks; sem
     * o sinal, queima a folha seguinte.
     */
    @GameTest(maxTicks = 30)
    public void observerObeysRedstone(GameTestHelper helper) {
        ResonanzObserverBlockEntity observer = form(helper);
        ServerLevel level = helper.getLevel();
        observer.setStoredEnergy(ResonanzObserverBlockEntity.CAPACITY);
        observer.inventory().setItem(0, new ItemStack(Items.PAPER, 2));
        BlockPos signal = at(ORIGIN, new BlockPos(-1, 1, 2));
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(observer.working() && holdsAll(level, observer), "ligado antes do sinal");
            helper.setBlock(signal, Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(!observer.working(), "com sinal desliga");
            helper.assertValueEqual(observer.refreshTimer(), 0, "a folha se perde");
            helper.assertTrue(!holdsAny(level, observer), "solta os chunks");
            helper.assertValueEqual(observer.inventory().getItem(0).getCount(), 1, "a outra folha espera");
            helper.setBlock(signal, Blocks.AIR);
        });
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(observer.working() && holdsAll(level, observer), "sem o sinal volta");
            helper.assertTrue(observer.inventory().getItem(0).isEmpty(), "queimou a outra folha");
            helper.succeed();
        });
    }

    /**
     * Dois observadores seguram os mesmos chunks; desmontando um, o tíquete fica onde o outro ainda segura, e o
     * desmontado não segura mais nada.
     */
    @GameTest(maxTicks = 20)
    public void observersShareChunks(GameTestHelper helper) {
        BlockPos firstOrigin = new BlockPos(0, 1, 1), secondOrigin = new BlockPos(4, 1, 1);
        ResonanzObserverBlockEntity first = form(helper, firstOrigin);
        ResonanzObserverBlockEntity second = form(helper, secondOrigin);
        ServerLevel level = helper.getLevel();
        for (ResonanzObserverBlockEntity observer : List.of(first, second)) {
            observer.setStoredEnergy(ResonanzObserverBlockEntity.CAPACITY);
            observer.inventory().setItem(0, new ItemStack(Items.PAPER));
        }
        BlockPos firstMaster = first.getBlockPos();
        ChunkPos shared = ChunkPos.containing(second.getBlockPos());
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(ResonanzObserverBlockEntity.chunks(firstMaster).contains(shared), "os raios se cruzam");
            helper.assertTrue(ResonanzTickets.holds(level, firstMaster, shared) && ResonanzTickets.holds(level, second.getBlockPos(), shared),
                    "os dois seguram o chunk do segundo");
            level.destroyBlock(helper.absolutePos(at(firstOrigin, new BlockPos(0, 2, 0))), false);
        });
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(!helper.getBlockState(at(firstOrigin, ResonanzObserverBlockEntity.MASTER)).is(SWBlocks.RESONANZ_OBSERVER.get()),
                    "o primeiro desmontou");
            helper.assertTrue(!ResonanzTickets.holds(level, firstMaster, shared), "o desmontado soltou");
            helper.assertTrue(ResonanzTickets.holds(level, second.getBlockPos(), shared), "o outro segue segurando");
            helper.assertTrue(ticketAt(level, shared), "o tíquete fica");
            helper.succeed();
        });
    }

    /**
     * O dono vai ao disco enquanto segura. Um observador que sumiu sem soltar (a arena limpa, o bloco trocado sem
     * efeitos) cai na conferência da abertura do servidor ({@code stillValid} do IE) e solta tudo; o que segue com
     * papel correndo continua segurando.
     */
    @GameTest(maxTicks = 20)
    public void observerTicketsNeedAValidOwner(GameTestHelper helper) {
        BlockPos goneOrigin = new BlockPos(0, 1, 1), keptOrigin = new BlockPos(4, 1, 1);
        ResonanzObserverBlockEntity gone = form(helper, goneOrigin);
        ResonanzObserverBlockEntity kept = form(helper, keptOrigin);
        ServerLevel level = helper.getLevel();
        for (ResonanzObserverBlockEntity observer : List.of(gone, kept)) {
            observer.setStoredEnergy(ResonanzObserverBlockEntity.CAPACITY);
            observer.inventory().setItem(0, new ItemStack(Items.PAPER));
        }
        BlockPos goneMaster = gone.getBlockPos(), keptMaster = kept.getBlockPos();
        ChunkPos goneChunk = ChunkPos.containing(goneMaster);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(ResonanzTickets.saved(level, goneMaster) && ResonanzTickets.saved(level, keptMaster), "os dois donos no disco");
            level.setBlock(goneMaster, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS);
            helper.assertTrue(ResonanzTickets.holds(level, goneMaster, goneChunk), "sumiu sem soltar");
            ResonanzTickets.revalidate(level);
            helper.assertTrue(!ResonanzTickets.saved(level, goneMaster), "o sumido sai da lista");
            helper.assertTrue(!ResonanzTickets.holds(level, goneMaster, goneChunk), "e solta os chunks");
            helper.assertTrue(ResonanzTickets.saved(level, keptMaster) && holdsAll(level, kept), "o que trabalha segue segurando");
            helper.succeed();
        });
    }

    /**
     * A lista da tela: os blocos com tique no servidor nos chunks dele, juntos por bloco e sem ele mesmo; o baú (que só
     * tem tique no cliente) fica de fora.
     */
    @GameTest(maxTicks = 5)
    public void observerListsTickingBlocks(GameTestHelper helper) {
        ResonanzObserverBlockEntity observer = form(helper);
        BlockPos furnaceA = new BlockPos(0, 1, 0), furnaceB = new BlockPos(1, 1, 0), hopper = new BlockPos(6, 1, 0), chest = new BlockPos(7, 1, 0);
        helper.setBlock(furnaceA, Blocks.FURNACE);
        helper.setBlock(furnaceB, Blocks.FURNACE);
        helper.setBlock(hopper, Blocks.HOPPER);
        helper.setBlock(chest, Blocks.CHEST);
        List<ResonanzObserverBlockEntity.Nearby> nearby = observer.nearby();
        ResonanzObserverBlockEntity.Nearby furnaces = null, hoppers = null;
        for (ResonanzObserverBlockEntity.Nearby entry : nearby) {
            helper.assertTrue(!entry.positions().contains(observer.getBlockPos()), "ele mesmo fica de fora");
            helper.assertTrue(!entry.positions().contains(helper.absolutePos(chest)), "o baú fica de fora");
            if (entry.positions().contains(helper.absolutePos(furnaceA))) furnaces = entry;
            if (entry.positions().contains(helper.absolutePos(hopper))) hoppers = entry;
        }
        helper.assertTrue(furnaces != null && furnaces.positions().contains(helper.absolutePos(furnaceB)), "as duas fornalhas na mesma linha");
        helper.assertTrue(hoppers != null && hoppers != furnaces, "o funil na linha dele");
        for (int i = 1; i < nearby.size(); i++) {
            helper.assertTrue(nearby.get(i - 1).name().getString().compareTo(nearby.get(i).name().getString()) <= 0, "pela ordem do nome");
        }
        helper.assertTrue(furnaces.display().startsWith(furnaces.positions().size() + "x "), "a linha conta os blocos");
        helper.succeed();
    }

    /** O bloco musical sobre a engenharia ressonante toca o som dela no lugar da nota; sobre a pedra, não. */
    @GameTest(maxTicks = 5)
    public void resonanzNoteReplacesTheNote(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos resonanz = new BlockPos(1, 1, 1), stone = new BlockPos(3, 1, 1);
        helper.setBlock(resonanz, SWBlocks.RESONANZ_ENGINEERING.get());
        helper.setBlock(stone, Blocks.STONE);
        helper.setBlock(resonanz.above(), Blocks.NOTE_BLOCK);
        helper.setBlock(stone.above(), Blocks.NOTE_BLOCK);
        BlockPos onResonanz = helper.absolutePos(resonanz.above()), onStone = helper.absolutePos(stone.above());
        helper.assertTrue(ResonanzNote.replaces(level, onResonanz, level.getBlockState(onResonanz)), "sobre a engenharia ressonante");
        helper.assertTrue(!ResonanzNote.replaces(level, onStone, level.getBlockState(onStone)), "sobre a pedra, a nota de sempre");
        // o evento do bloco passa pelo gancho sem quebrar nada
        level.blockEvent(onResonanz, Blocks.NOTE_BLOCK, 0, 0);
        helper.runAfterDelay(1, helper::succeed);
    }
}
