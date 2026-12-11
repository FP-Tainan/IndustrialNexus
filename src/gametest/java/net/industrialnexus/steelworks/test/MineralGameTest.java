package net.industrialnexus.steelworks.test;

import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.SampleDrillBlock;
import net.industrialnexus.steelworks.block.entity.CoresampleBlockEntity;
import net.industrialnexus.steelworks.block.entity.SampleDrillBlockEntity;
import net.industrialnexus.steelworks.item.CoresampleItem;
import net.industrialnexus.steelworks.item.SurveyToolsItem;
import net.industrialnexus.steelworks.mineral.MineralVein;
import net.industrialnexus.steelworks.mineral.Minerals;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.MapDecorations;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Veios minerais: as misturas lidas e divididas pela soma; os biomas de cada uma; o peso de cada veio numa coluna pela
 * saturação e a chance de rejeito pela distância ao centro; o veio que entra em todo bioma na geração; as pistas das
 * ferramentas de prospecção, cada vez mais precisas; a sonda que tira o testemunho em 200 batidas e para com redstone
 * ou sem chão; o testemunho posto, recolhido, quebrado e marcado no mapa; o comando; e o salvamento.
 */
public class MineralGameTest {
    private static final Identifier BANDED_IRON = Steelworks.id("banded_iron");
    private static final Identifier SEABED = Steelworks.id("ancient_seabed");
    private static final Identifier DEBRIS = Steelworks.id("ancient_debris");

    /**
     * Tira os veios que chegam a menos de {@code margin} blocos da coluna: a prova quer só o dela. Só os que cobrem a
     * coluna — as provas rodam juntas, lado a lado, e apagar mais longe apagaria o veio de outra.
     */
    private static void clearAround(ServerLevel level, BlockPos center, int margin) {
        Minerals minerals = Minerals.get(level);
        for (MineralVein vein : minerals.veins()) {
            long dx = vein.pos().x() - center.getX(), dz = vein.pos().z() - center.getZ();
            long reach = vein.radius() + (long) margin;
            if (dx * dx + dz * dz < reach * reach) minerals.removeVein(vein);
        }
    }

    /**
     * Colunas longe de tudo para as provas que só leem os dados dos veios (sem bloco nenhum ali): cada prova tem a sua
     * e nenhum chunk se gera tão longe.
     */
    private static final BlockPos SURVEY_FAR = new BlockPos(5_000_000, 64, 5_000_000);
    private static final BlockPos COMMAND_FAR = new BlockPos(5_100_000, 64, 5_000_000);

    private static MineralVein vein(GameTestHelper helper, Identifier mineral, BlockPos center, int radius) {
        ServerLevel level = helper.getLevel();
        clearAround(level, center, radius);
        MineralVein vein = new MineralVein(new ColumnPos(center.getX(), center.getZ()), mineral, radius);
        Minerals.get(level).addVein(vein);
        return vein;
    }

    private static String key(Component text) {
        return text.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : text.getString();
    }

    /** As 22 misturas: as chances de minério e de rejeito somam um; um minério ausente no Nexus fica sem item. */
    @GameTest(maxTicks = 1)
    public void mixesAreLoadedAndNormalized(GameTestHelper helper) {
        helper.assertValueEqual(SWRecipes.MINERAL.all().size(), 22, "misturas minerais");
        for (SWRecipes.MineralMix mix : SWRecipes.MINERAL.all()) {
            double ores = 0, spoils = 0;
            for (SWRecipes.MineralChance chance : mix.ores()) ores += chance.chance();
            for (SWRecipes.MineralChance chance : mix.spoils()) spoils += chance.chance();
            helper.assertTrue(Math.abs(ores - 1) < 1e-4, mix.id() + ": minérios somam " + ores);
            helper.assertTrue(Math.abs(spoils - 1) < 1e-4, mix.id() + ": rejeitos somam " + spoils);
            helper.assertTrue(mix.weight() > 0, mix.id() + ": peso");
        }
        SWRecipes.MineralMix iron = SWRecipes.mineral(BANDED_IRON);
        helper.assertTrue(iron != null, "a mistura de ferro bandado");
        helper.assertValueEqual(iron.ores().getFirst().item(), Items.IRON_ORE, "o primeiro minério do ferro bandado");
        helper.assertTrue(Math.abs(iron.ores().getFirst().chance() - 0.8F) < 1e-4, "a chance do minério de ferro");
        helper.assertValueEqual(iron.translationKey(), "mineral.industrialnexus.banded_iron", "a chave do nome");
        helper.assertValueEqual(iron.background(), Blocks.STONE, "a pedra do testemunho");
        SWRecipes.MineralMix debris = SWRecipes.mineral(DEBRIS);
        helper.assertValueEqual(debris.background(), Blocks.POLISHED_BLACKSTONE, "a pedra do testemunho do Nether");
        // o sorteio do minério sempre acha um item com chances que somam um
        for (int i = 0; i < 50; i++) helper.assertTrue(!iron.randomOre(helper.getLevel().getRandom()).isEmpty(), "minério sorteado vazio");
        helper.succeed();
    }

    /** O ferro bandado serve a qualquer bioma da superfície; o leito marinho, só às praias e mares quentes; o Nether, só ao Nether. */
    @GameTest(maxTicks = 1)
    public void mixesFollowTheirBiomes(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
        var plains = biomes.getOrThrow(Biomes.PLAINS);
        var beach = biomes.getOrThrow(Biomes.BEACH);
        var wastes = biomes.getOrThrow(Biomes.NETHER_WASTES);
        SWRecipes.MineralMix iron = SWRecipes.mineral(BANDED_IRON), seabed = SWRecipes.mineral(SEABED), debris = SWRecipes.mineral(DEBRIS);
        helper.assertTrue(iron.validBiome(plains) && iron.validBiome(beach), "ferro bandado na superfície");
        helper.assertTrue(!iron.validBiome(wastes), "ferro bandado não é do Nether");
        helper.assertTrue(seabed.validBiome(beach) && !seabed.validBiome(plains), "o leito marinho só na praia");
        helper.assertTrue(debris.validBiome(wastes) && !debris.validBiome(plains), "os destroços antigos só no Nether");
        helper.succeed();
    }

    /**
     * Dois veios que se cruzam: a coluna no centro de um dá mais peso a ele; fora dos dois, nada. A chance de rejeito é
     * zero no centro, um na borda e 3d² − 2d³ do quadrado da distância relativa no meio.
     */
    @GameTest(maxTicks = 1)
    public void veinsWeighBySaturation(GameTestHelper helper) {
        Minerals minerals = new Minerals();
        MineralVein near = new MineralVein(new ColumnPos(0, 0), BANDED_IRON, 20);
        MineralVein far = new MineralVein(new ColumnPos(30, 0), SEABED, 40);
        minerals.addVein(near);
        minerals.addVein(far);
        Minerals.WorldInfo info = minerals.info(new ColumnPos(0, 0));
        helper.assertValueEqual(info.veins().size(), 2, "veios na coluna do centro");
        int nearWeight = 0, farWeight = 0;
        for (Minerals.WorldInfo.Entry entry : info.veins()) {
            if (entry.vein() == near) nearWeight = entry.weight();
            else farWeight = entry.weight();
        }
        // saturações 1 e 1 − 900/1600 = 0,4375: pesos 695 e 304
        helper.assertValueEqual(nearWeight, 695, "peso do veio do centro");
        helper.assertValueEqual(farWeight, 304, "peso do outro veio");
        helper.assertValueEqual(minerals.info(new ColumnPos(-25, 0)).veins().size(), 0, "veios fora dos dois");
        helper.assertTrue(near.failChance(BlockPos.ZERO) == 0, "rejeito no centro");
        helper.assertTrue(Math.abs(near.failChance(new BlockPos(20, 0, 0)) - 1) < 1e-9, "rejeito na borda");
        helper.assertTrue(Math.abs(near.failChance(new BlockPos(10, 0, 0)) - 0.15625) < 1e-9, "rejeito a meio raio");
        // o veio esgota quando o que se tirou chega ao rendimento
        minerals.setDepletion(near, Minerals.YIELD - 1);
        helper.assertTrue(!near.isDepleted(), "ainda falta um");
        minerals.deplete(near);
        helper.assertTrue(near.isDepleted(), "esgotado");
        minerals.deplete(near);
        helper.assertValueEqual(near.depletion(), Minerals.YIELD, "não passa do rendimento");
        helper.succeed();
    }

    /** O veio passa pelo arquivo do mundo inteiro: posição, mistura, raio e o quanto já se tirou. */
    @GameTest(maxTicks = 1)
    public void veinsSurviveSaving(GameTestHelper helper) {
        Minerals minerals = new Minerals();
        MineralVein vein = new MineralVein(new ColumnPos(-7, 12), SEABED, 33);
        minerals.addVein(vein);
        minerals.setDepletion(vein, 1234);
        var json = Minerals.CODEC.encodeStart(JsonOps.INSTANCE, minerals).getOrThrow();
        Minerals back = Minerals.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        helper.assertValueEqual(back.veins().size(), 1, "veios lidos de volta");
        MineralVein read = back.veins().getFirst();
        helper.assertValueEqual(read.pos(), new ColumnPos(-7, 12), "centro");
        helper.assertValueEqual(read.mineralId(), SEABED, "mistura");
        helper.assertValueEqual(read.radius(), 33, "raio");
        helper.assertValueEqual(read.depletion(), 1234, "esgotamento");
        helper.succeed();
    }

    /** O veio entra na geração de todo bioma, junto com os minérios ({@code neoforge:any} no IE). */
    @GameTest(maxTicks = 1)
    public void veinFeatureIsInEveryBiome(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        ResourceKey<PlacedFeature> key = ResourceKey.create(Registries.PLACED_FEATURE, Steelworks.id("mineral_veins"));
        var placed = access.lookupOrThrow(Registries.PLACED_FEATURE).getOrThrow(key);
        for (ResourceKey<Biome> biome : List.of(Biomes.PLAINS, Biomes.DESERT, Biomes.NETHER_WASTES, Biomes.THE_END)) {
            boolean found = false;
            for (var step : access.lookupOrThrow(Registries.BIOME).getOrThrow(biome).value().getGenerationSettings().features()) {
                if (step.contains(placed)) found = true;
            }
            helper.assertTrue(found, "o veio não está na geração de " + biome.identifier());
        }
        helper.succeed();
    }

    /**
     * A 10 blocos a oeste do centro: a primeira leitura só diz o nome; repetir no mesmo ponto não conta; a 5 blocos dali
     * diz o rumo (a leste); a seguinte também a distância; no centro, que é ali mesmo. No vidro, nem começa.
     */
    @GameTest(maxTicks = 1)
    public void surveyHintsGetSharper(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = SURVEY_FAR;
        MineralVein vein = vein(helper, BANDED_IRON, center, 24);
        var player = helper.makeMockServerPlayerInLevel();
        ItemStack tools = new ItemStack(SWItems.SURVEY_TOOLS.get());
        SurveyToolsItem.survey(tools, player, center.offset(-10, 0, 0));
        List<SurveyToolsItem.Hint> hints = SurveyToolsItem.hints(tools, level.dimension(), vein.pos());
        helper.assertValueEqual(hints.size(), 1, "pistas depois da primeira leitura");
        helper.assertValueEqual(key(hints.getFirst().text()), "chat.industrialnexus.steelworks.survey.hint.1", "a primeira pista");
        SurveyToolsItem.survey(tools, player, center.offset(-9, 0, 1));
        helper.assertValueEqual(SurveyToolsItem.hints(tools, level.dimension(), vein.pos()).size(), 1, "pistas perto demais");
        SurveyToolsItem.survey(tools, player, center.offset(-5, 0, 0));
        hints = SurveyToolsItem.hints(tools, level.dimension(), vein.pos());
        helper.assertValueEqual(hints.size(), 2, "pistas depois da segunda leitura");
        TranslatableContents second = (TranslatableContents) hints.get(1).text().getContents();
        helper.assertValueEqual(second.getKey(), "chat.industrialnexus.steelworks.survey.hint.2", "a segunda pista");
        helper.assertValueEqual(key((Component) second.getArgs()[1]), "chat.industrialnexus.steelworks.survey.direction.6", "o rumo do centro");
        SurveyToolsItem.survey(tools, player, center.offset(0, 0, -6));
        hints = SurveyToolsItem.hints(tools, level.dimension(), vein.pos());
        TranslatableContents third = (TranslatableContents) hints.get(2).text().getContents();
        helper.assertValueEqual(third.getKey(), "chat.industrialnexus.steelworks.survey.hint.3", "a terceira pista");
        helper.assertValueEqual(third.getArgs()[1], 6L, "a distância ao centro");
        helper.assertValueEqual(key((Component) third.getArgs()[2]), "chat.industrialnexus.steelworks.survey.direction.0", "ao sul");
        SurveyToolsItem.survey(tools, player, center);
        hints = SurveyToolsItem.hints(tools, level.dimension(), vein.pos());
        helper.assertValueEqual(key(hints.get(3).text()), "chat.industrialnexus.steelworks.survey.hint.center", "no centro");
        // sobre o vidro a ferramenta nem começa
        helper.setBlock(new BlockPos(0, 1, 0), Blocks.GLASS);
        helper.setBlock(new BlockPos(2, 1, 0), Blocks.STONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, tools);
        BlockPos glass = helper.absolutePos(new BlockPos(0, 1, 0)), stone = helper.absolutePos(new BlockPos(2, 1, 0));
        tools.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(glass), Direction.UP, glass, false)));
        helper.assertTrue(!player.isUsingItem(), "não devia prospectar sobre vidro");
        tools.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(stone), Direction.UP, stone, false)));
        helper.assertTrue(player.isUsingItem(), "devia prospectar sobre pedra");
        helper.succeed();
    }

    private static SampleDrillBlockEntity placeDrill(GameTestHelper helper, BlockPos local) {
        BlockState state = SWBlocks.SAMPLE_DRILL.get().defaultBlockState();
        helper.setBlock(local.below(), Blocks.STONE);
        helper.setBlock(local, state);
        state.getBlock().setPlacedBy(helper.getLevel(), helper.absolutePos(local), state, null, ItemStack.EMPTY);
        SampleDrillBlockEntity drill = (SampleDrillBlockEntity) helper.getBlockEntity(local, SampleDrillBlockEntity.class);
        drill.energy().setStored(drill.energy().capacity());
        return drill;
    }

    /**
     * Carregada e clicada, a sonda gira 199 batidas a 40 Flux cada e tira o testemunho: o veio inteiro, com a
     * saturação de onde ela está. Clicando de novo, o testemunho sai para o jogador.
     */
    // 199 batidas de sondagem; a folga é para a corrida carregada, em que a arena às vezes começa a girar atrasada
    @GameTest(maxTicks = 300)
    public void drillTakesACoreSample(GameTestHelper helper) {
        BlockPos local = new BlockPos(1, 2, 1);
        BlockPos absolute = helper.absolutePos(local);
        // um veio pequeno, que não chega às arenas do lado
        MineralVein vein = vein(helper, BANDED_IRON, absolute.offset(3, 0, 0), 8);
        SampleDrillBlockEntity drill = placeDrill(helper, local);
        helper.assertTrue(helper.getBlockState(local.above(2)).is(SWBlocks.SAMPLE_DRILL.get()), "as três partes da sonda");
        long full = drill.energy().stored();
        var player = helper.makeMockServerPlayerInLevel();
        helper.assertTrue(drill.interact(player), "o clique devia começar a sondagem");
        helper.assertValueEqual(drill.process, 1, "o processo começa em 1");
        helper.runAfterDelay(100, () -> helper.assertTrue(drill.isRunning(), "a sonda devia estar rodando na metade"));
        helper.succeedWhen(() -> {
            helper.assertTrue(!drill.sample().isEmpty(), "o testemunho ainda não saiu");
            helper.assertValueEqual(drill.process, 0, "o processo volta a zero");
            helper.assertTrue(!drill.isRunning(), "a sonda devia parar");
            helper.assertValueEqual(full - drill.energy().stored(), SampleDrillBlockEntity.CONSUMPTION * 199, "energia gasta");
            CoresampleItem.Data data = drill.sample().get(SWComponents.CORESAMPLE.get());
            helper.assertValueEqual(data.position(), new CoresampleItem.Position(helper.getLevel().dimension(), absolute.getX(), absolute.getZ()), "lugar da amostra");
            helper.assertValueEqual(data.veins().size(), 1, "veios na amostra");
            CoresampleItem.VeinSample sample = data.veins().getFirst();
            helper.assertValueEqual(sample.mineral(), BANDED_IRON, "mistura da amostra");
            helper.assertTrue(sample.percentage() == 1, "o veio é a coluna inteira");
            helper.assertTrue(Math.abs(sample.saturation() - (1 - vein.failChance(absolute))) < 1e-9, "saturação no lugar da sonda");
            helper.assertTrue(drill.interact(player), "o clique devia entregar o testemunho");
            helper.assertTrue(drill.sample().isEmpty(), "a sonda devia ficar vazia");
            List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(player.blockPosition()).inflate(1),
                    item -> item.getItem().is(SWItems.CORESAMPLE.get()) && item.getItem().get(SWComponents.CORESAMPLE.get()).equals(data));
            helper.assertValueEqual(dropped.size(), 1, "testemunhos entregues");
        });
    }

    /** Com sinal de redstone, ou sem nada embaixo, a sonda não sai do lugar; tirando o sinal, segue. */
    @GameTest(maxTicks = 40)
    public void drillStopsWithRedstoneOrNoGround(GameTestHelper helper) {
        SampleDrillBlockEntity drill = placeDrill(helper, new BlockPos(1, 2, 1));
        SampleDrillBlockEntity floating = placeDrill(helper, new BlockPos(4, 2, 1));
        helper.setBlock(new BlockPos(4, 1, 1), Blocks.AIR);
        helper.setBlock(new BlockPos(0, 2, 1), Blocks.REDSTONE_BLOCK);
        var player = helper.makeMockServerPlayerInLevel();
        drill.interact(player);
        floating.interact(player);
        helper.runAfterDelay(10, () -> {
            helper.assertValueEqual(drill.process, 1, "com sinal a sonda devia parar");
            helper.assertValueEqual(floating.process, 1, "sem chão a sonda devia parar");
            helper.setBlock(new BlockPos(0, 2, 1), Blocks.AIR);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(drill.process > 5, "sem o sinal a sonda devia seguir");
            helper.assertValueEqual(floating.process, 1, "sem chão continua parada");
        });
    }

    /** Sem energia para a primeira batida, o clique não começa nada; quebrar uma parte leva as outras. */
    @GameTest(maxTicks = 1)
    public void drillNeedsEnergyAndBreaksWhole(GameTestHelper helper) {
        SampleDrillBlockEntity drill = placeDrill(helper, new BlockPos(1, 2, 1));
        drill.energy().setStored(SampleDrillBlockEntity.CONSUMPTION - 1);
        drill.interact(helper.makeMockServerPlayerInLevel());
        helper.assertValueEqual(drill.process, 0, "sem energia não começa");
        helper.getLevel().destroyBlock(helper.absolutePos(new BlockPos(1, 3, 1)), false);
        for (int i = 0; i < 3; i++) {
            helper.assertTrue(!helper.getBlockState(new BlockPos(1, 2 + i, 1)).is(SWBlocks.SAMPLE_DRILL.get()), "sobrou a parte " + i);
        }
        helper.succeed();
    }

    private static ItemStack sampleStack(GameTestHelper helper) {
        ItemStack stack = new ItemStack(SWItems.CORESAMPLE.get());
        stack.set(SWComponents.CORESAMPLE.get(), new CoresampleItem.Data(
                new CoresampleItem.Position(helper.getLevel().dimension(), 40, -12),
                List.of(new CoresampleItem.VeinSample(BANDED_IRON, 300, 0.75, 1)), 1000));
        return stack;
    }

    /**
     * Agachado, o testemunho vai para o chão virado para quem pôs; agachado de novo, volta para o jogador com os mesmos
     * dados; quebrado com a picareta, também.
     */
    @GameTest(maxTicks = 1)
    public void coreSamplePlacesAndComesBack(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        var player = helper.makeMockServerPlayerInLevel();
        player.setShiftKeyDown(true);
        player.setYRot(0);
        ItemStack stack = sampleStack(helper);
        CoresampleItem.Data data = stack.get(SWComponents.CORESAMPLE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos floor = helper.absolutePos(new BlockPos(1, 1, 1));
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false)));
        BlockPos at = new BlockPos(1, 2, 1);
        helper.assertTrue(helper.getBlockState(at).is(SWBlocks.CORESAMPLE.get()), "o testemunho devia estar no chão");
        helper.assertValueEqual(helper.getBlockState(at).getValue(net.industrialnexus.steelworks.block.CoresampleBlock.FACING),
                player.getDirection().getOpposite(), "virado para quem pôs");
        CoresampleBlockEntity placed = (CoresampleBlockEntity) helper.getBlockEntity(at, CoresampleBlockEntity.class);
        helper.assertValueEqual(placed.sample(), data, "os dados no bloco");
        placed.pickUp(player);
        helper.assertBlockPresent(Blocks.AIR, at);
        // caixa curta e os mesmos dados: o testemunho que a sonda da arena do lado entrega não entra na conta
        List<ItemEntity> back = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(player.blockPosition()).inflate(1),
                item -> item.getItem().is(SWItems.CORESAMPLE.get()) && data.equals(item.getItem().get(SWComponents.CORESAMPLE.get())));
        helper.assertValueEqual(back.size(), 1, "testemunhos recolhidos");
        helper.assertValueEqual(back.getFirst().getItem().get(SWComponents.CORESAMPLE.get()), data, "os dados recolhidos");
        back.getFirst().discard();
        // quebrado: o saque copia os dados
        helper.setBlock(at, SWBlocks.CORESAMPLE.get().defaultBlockState());
        ((CoresampleBlockEntity) helper.getBlockEntity(at, CoresampleBlockEntity.class)).setSample(data);
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        List<ItemStack> drops = net.minecraft.world.level.block.Block.getDrops(helper.getBlockState(at), helper.getLevel(), helper.absolutePos(at),
                helper.getLevel().getBlockEntity(helper.absolutePos(at)), player, pickaxe);
        helper.assertValueEqual(drops.size(), 1, "o que o testemunho quebrado dá");
        helper.assertValueEqual(drops.getFirst().get(SWComponents.CORESAMPLE.get()), data, "os dados do testemunho quebrado");
        helper.succeed();
    }

    /** Com um mapa da mesma dimensão o testemunho vira um alvo no mapa, com os veios; outro clique tira o alvo. */
    @GameTest(maxTicks = 1)
    public void coreSampleMarksTheMap(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = new BlockPos(1, 2, 1);
        helper.setBlock(at, SWBlocks.CORESAMPLE.get().defaultBlockState());
        CoresampleBlockEntity placed = (CoresampleBlockEntity) helper.getBlockEntity(at, CoresampleBlockEntity.class);
        CoresampleItem.Data data = sampleStack(helper).get(SWComponents.CORESAMPLE.get());
        placed.setSample(data);
        ItemStack map = MapItem.create(level, 40, -12, (byte) 0, false, false);
        Player player = helper.makeMockServerPlayerInLevel();
        placed.toggleOnMap(map, player);
        String ident = CoresampleBlockEntity.MAP_PREFIX + new ColumnPos(40, -12);
        MapDecorations decorations = map.get(DataComponents.MAP_DECORATIONS);
        helper.assertTrue(decorations != null && decorations.decorations().containsKey(ident), "o alvo no mapa");
        MapDecorations.Entry entry = decorations.decorations().get(ident);
        helper.assertTrue(entry.x() == 40.5 && entry.z() == -11.5, "o alvo no meio da coluna");
        Map<String, List<Identifier>> minerals = map.get(SWComponents.CORESAMPLE_MAP_DATA.get());
        helper.assertValueEqual(minerals.get(ident), List.of(BANDED_IRON), "os veios do alvo");
        placed.toggleOnMap(map, player);
        helper.assertTrue(!map.get(DataComponents.MAP_DECORATIONS).decorations().containsKey(ident), "o segundo clique tira o alvo");
        helper.assertTrue(!map.get(SWComponents.CORESAMPLE_MAP_DATA.get()).containsKey(ident), "e os veios dele");
        // longe demais do mapa (mais de 63 pixels do meio): não marca
        ItemStack farMap = MapItem.create(level, 40 + 200, -12, (byte) 0, false, false);
        placed.toggleOnMap(farMap, player);
        MapDecorations farDecorations = farMap.getOrDefault(DataComponents.MAP_DECORATIONS, MapDecorations.EMPTY);
        helper.assertTrue(!farDecorations.decorations().containsKey(ident), "fora do mapa não devia marcar");
        helper.succeed();
    }

    /** A dica: a parte do veio, a saturação, o rendimento que ainda se espera (tirada a chance de rejeito), o lugar e a idade. */
    @GameTest(maxTicks = 1)
    public void coreSampleTooltip(GameTestHelper helper) {
        CoresampleItem.Data data = sampleStack(helper).get(SWComponents.CORESAMPLE.get());
        List<Component> lines = new ArrayList<>();
        CoresampleItem.info(data, lines::add, net.minecraft.ChatFormatting.GRAY, helper.getLevel(), true, true);
        helper.assertValueEqual(lines.size(), 6, "linhas da dica");
        // a porcentagem sai no formato do idioma do sistema, como no IE (100,00 no Brasil)
        String percent = new java.text.DecimalFormat("0.00").format(100) + "% ";
        helper.assertTrue(lines.getFirst().getString().startsWith(percent), "a parte do veio: " + lines.getFirst().getString());
        TranslatableContents yield = (TranslatableContents) lines.get(2).getSiblings().getFirst().getContents();
        // (38.400 − 300) × (1 − 0,05)
        helper.assertValueEqual(yield.getArgs()[0], 36195, "rendimento esperado");
        helper.assertValueEqual(key(lines.get(3)), "desc.industrialnexus.steelworks.dimension.overworld", "a dimensão");
        List<Component> parts = CoresampleItem.age(1_728_000 + 2 * 72_000 + 3 * 1_200 + 5).getSiblings();
        helper.assertValueEqual(parts.size(), 3, "partes da idade");
        String[] units = {"day", "hour", "minute"};
        for (int i = 0; i < 3; i++) {
            TranslatableContents part = (TranslatableContents) parts.get(i).getContents();
            helper.assertValueEqual(part.getKey(), "desc.industrialnexus.steelworks.time." + units[i], "unidade da idade");
            helper.assertValueEqual(part.getArgs()[0], Integer.toString(i + 1), "quantidade da idade");
        }
        helper.succeed();
    }

    /** {@code /steelworks mineral put} põe um veio; {@code setDepletion} muda o esgotamento dos veios da coluna. */
    @GameTest(maxTicks = 1)
    public void mineralCommand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = COMMAND_FAR;
        clearAround(level, center, 64);
        var server = level.getServer();
        String in = "execute in " + level.dimension().identifier() + " run ";
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
                in + "steelworks mineral put " + BANDED_IRON + " 16 " + center.getX() + " " + center.getZ());
        Minerals.WorldInfo info = Minerals.info(level, center);
        helper.assertValueEqual(info.veins().size(), 1, "veios depois do comando");
        MineralVein vein = info.veins().getFirst().vein();
        helper.assertValueEqual(vein.radius(), 16, "raio do veio do comando");
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
                in + "steelworks mineral setDepletion 500 " + center.getX() + " " + center.getZ());
        helper.assertValueEqual(vein.depletion(), 500, "esgotamento depois do comando");
        helper.succeed();
    }
}
