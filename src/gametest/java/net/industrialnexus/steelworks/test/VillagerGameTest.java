package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.WorkbenchBlock;
import net.industrialnexus.steelworks.mineral.MineralVein;
import net.industrialnexus.steelworks.mineral.Minerals;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.village.SWVillagers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.behavior.GiveGiftToHero;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.MapDecorations;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Fatia 8q: os aldeões do IE. As profissões e os blocos de trabalho, as trocas de cada nível (duas diferentes, como na
 * 1.21.1), a peça de revólver que se refaz depois da troca, o mapa de veio, o presente ao herói, o baú e as casas.
 */
public class VillagerGameTest {
    /** Longe de tudo, para o mapa de veio: nenhum chunk se gera ali e o veio da prova é o único. */
    private static final BlockPos FAR = new BlockPos(5_200_000, 64, 5_000_000);

    private static Holder<VillagerProfession> profession(GameTestHelper helper, ResourceKey<VillagerProfession> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.VILLAGER_PROFESSION).getOrThrow(key);
    }

    /** Um aldeão parado, já com a profissão e o nível. */
    private static Villager villager(GameTestHelper helper, ResourceKey<VillagerProfession> key, int level) {
        Villager villager = EntityTypes.VILLAGER.create(helper.getLevel(), EntitySpawnReason.MOB_SUMMONED);
        helper.assertTrue(villager != null, "deveria criar o aldeão");
        villager.setPos(helper.absoluteVec(new Vec3(2.5, 1, 2.5)));
        villager.setNoAi(true);
        villager.setVillagerData(villager.getVillagerData().withProfession(profession(helper, key)).withLevel(level));
        helper.getLevel().addFreshEntity(villager);
        return villager;
    }

    private static String key(Component text) {
        return text.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : text.getString();
    }

    private static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }

    /** Os quatro blocos de trabalho: cada um é o lugar de uma profissão e entra na lista dos que um aldeão procura. */
    @GameTest(maxTicks = 1)
    public void jobSitesAndProfessions(GameTestHelper helper) {
        Map<ResourceKey<VillagerProfession>, Block> sites = Map.of(
                SWVillagers.ENGINEER, SWBlocks.TURNTABLE.get(), SWVillagers.MACHINIST, SWBlocks.ENGINEERS_CRAFTING_TABLE.get(),
                SWVillagers.ELECTRICIAN, SWBlocks.CIRCUIT_TABLE.get(), SWVillagers.GUNSMITH, SWBlocks.ENGINEERS_WORKBENCH.get());
        for (Map.Entry<ResourceKey<VillagerProfession>, Block> entry : sites.entrySet()) {
            Holder<PoiType> poi = PoiTypes.forState(entry.getValue().defaultBlockState()).orElse(null);
            helper.assertTrue(poi != null, entry.getValue() + " deveria ser um lugar de trabalho");
            helper.assertTrue(poi.is(PoiTypeTags.ACQUIRABLE_JOB_SITE), poi + " deveria estar entre os que o aldeão procura");
            VillagerProfession profession = profession(helper, entry.getKey()).value();
            helper.assertTrue(profession.acquirableJobSite().test(poi), entry.getKey() + " deveria aceitar " + poi);
            helper.assertValueEqual(key(profession.name()), "entity.industrialnexus.villager." + entry.getKey().identifier().getPath(),
                    "nome da profissão");
            helper.assertTrue(profession.workSound() != null, entry.getKey() + " deveria ter som de trabalho");
        }
        // as peças de enfeite das bancadas de duas peças não contam (o assembleStates do IE)
        helper.assertTrue(PoiTypes.forState(SWBlocks.ENGINEERS_WORKBENCH.get().defaultBlockState().setValue(WorkbenchBlock.DUMMY, true)).isEmpty(),
                "a peça de enfeite da prancheta não é lugar de trabalho");
        helper.assertTrue(PoiTypes.forState(SWBlocks.CIRCUIT_TABLE.get().defaultBlockState().setValue(WorkbenchBlock.DUMMY, true)).isEmpty(),
                "a peça de enfeite da bancada de circuitos não é lugar de trabalho");
        helper.succeed();
    }

    /** Toda troca de toda profissão e nível tem itens que existem; as contagens e os preços do IE. */
    @GameTest(maxTicks = 1)
    public void everyListingResolves(GameTestHelper helper) {
        int[][] sizes = { { 3, 4, 3, 3, 2 }, { 3, 3, 4, 4, 2 }, { 3, 3, 4, 3, 2 }, { 3, 2, 2, 3, 2 } };
        List<ResourceKey<VillagerProfession>> keys = List.of(SWVillagers.ENGINEER, SWVillagers.MACHINIST, SWVillagers.ELECTRICIAN, SWVillagers.GUNSMITH);
        Villager villager = villager(helper, SWVillagers.ENGINEER, 1);
        for (int p = 0; p < keys.size(); p++) {
            for (int level = 1; level <= 5; level++) {
                List<SWVillagers.Listing> listings = SWVillagers.listings(profession(helper, keys.get(p)), level);
                helper.assertTrue(listings != null, keys.get(p) + " deveria ter trocas");
                helper.assertValueEqual(listings.size(), sizes[p][level - 1], keys.get(p) + " nível " + level);
                for (SWVillagers.Listing listing : listings) {
                    // o grupo sorteia: várias vezes para passar por todas
                    for (int i = 0; i < 12; i++) {
                        SWVillagers.Generated generated = listing.generate(villager, null, villager.getRandom());
                        if (generated == null) {
                            helper.assertTrue(listing == SWVillagers.OREVEIN_MAP, "só o mapa de veio pode faltar (sem veio perto)");
                            continue;
                        }
                        MerchantOffer offer = generated.offer();
                        helper.assertTrue(!offer.getResult().isEmpty(), keys.get(p) + " nível " + level + ": resultado vazio");
                        helper.assertTrue(offer.getItemCostA().item().value() != Items.AIR, keys.get(p) + " nível " + level + ": custo vazio");
                        offer.getItemCostB().ifPresent(cost -> helper.assertTrue(cost.item().value() != Items.AIR, "segundo custo vazio"));
                    }
                }
            }
        }
        // umas trocas conferidas uma a uma
        MerchantOffer coke = SWVillagers.listings(profession(helper, SWVillagers.MACHINIST), 1).getFirst().generate(villager, null, villager.getRandom()).offer();
        helper.assertTrue(coke.getItemCostA().item().value() == BuiltInRegistries.ITEM.getValue(Steelworks.id("coke")), "o mecânico compra coque");
        helper.assertValueEqual(coke.getItemCostA().count(), 8, "oito de coque por esmeralda");
        helper.assertTrue(coke.getResult().is(Items.EMERALD), "paga com esmeralda");
        MerchantOffer blueprint = SWVillagers.listings(profession(helper, SWVillagers.MACHINIST), 1).get(2).generate(villager, null, villager.getRandom()).offer();
        helper.assertValueEqual(blueprint.getResult().get(SWComponents.BLUEPRINT.get()), "components", "planta de componentes");
        helper.assertValueEqual(blueprint.getItemCostA().count(), 4, "quatro esmeraldas pela planta");
        helper.assertValueEqual(blueprint.getMaxUses(), 3, "três plantas");
        helper.assertTrue(Math.abs(blueprint.getPriceMultiplier() - 0.2F) < 1e-6, "a fama pesa 0,2 na planta");
        MerchantOffer rope = SWVillagers.listings(profession(helper, SWVillagers.ENGINEER), 3).getFirst().generate(villager, null, villager.getRandom()).offer();
        helper.assertValueEqual(id(rope.getItemCostA().itemStack()), "connector_structural", "o engenheiro quer um conector estrutural");
        helper.assertValueEqual(rope.getItemCostB().map(c -> id(c.itemStack())).orElse(""), "wire_coil_rope", "e uma bobina de corda");
        helper.assertValueEqual(rope.getXp(), 20, "experiência da corda");
        villager.discard();
        helper.succeed();
    }

    /** Cada nível dá duas trocas diferentes da lista do nível, como no IE. */
    @GameTest(maxTicks = 1)
    public void levelGivesTwoDifferentTrades(GameTestHelper helper) {
        Villager villager = villager(helper, SWVillagers.ENGINEER, 2);
        MerchantOffers offers = villager.getOffers();
        helper.assertValueEqual(offers.size(), 2, "trocas do engenheiro no nível 2");
        Set<String> allowed = Set.of("steel_scaffolding", "steel_catwalk", "aluminum_scaffolding", "aluminum_catwalk");
        Set<String> seen = new HashSet<>();
        for (MerchantOffer offer : offers) {
            String result = id(offer.getResult());
            helper.assertTrue(allowed.contains(result), "troca fora da lista do nível 2: " + result);
            helper.assertValueEqual(offer.getResult().getCount(), 4, "quatro por esmeralda");
            helper.assertTrue(offer.getItemCostA().item().value() == Items.EMERALD && offer.getItemCostA().count() == 1, "uma esmeralda");
            seen.add(result);
        }
        helper.assertValueEqual(seen.size(), 2, "as duas trocas são diferentes");
        villager.discard();
        helper.succeed();
    }

    /** A peça de revólver: qualidades sorteadas, uma troca só, e depois da troca vem outra peça no lugar. */
    @GameTest(maxTicks = 1)
    public void revolverPieceRerolls(GameTestHelper helper) {
        Villager villager = villager(helper, SWVillagers.GUNSMITH, 5);
        MerchantOffers offers = villager.getOffers();
        helper.assertValueEqual(offers.size(), 2, "o espingardeiro no nível 5 tem as duas peças");
        Set<String> parts = Set.of("gunpart_barrel", "gunpart_drum", "gunpart_hammer");
        for (MerchantOffer offer : offers) {
            helper.assertTrue(parts.contains(id(offer.getResult())), "peça de revólver: " + id(offer.getResult()));
            helper.assertTrue(offer.getResult().has(SWComponents.REVOLVER_PERKS.get()), "a peça tem qualidades");
            helper.assertValueEqual(offer.getMaxUses(), 1, "uma troca só");
            helper.assertValueEqual(offer.getXp(), 45, "experiência da peça");
            int price = offer.getItemCostA().count();
            helper.assertTrue(price >= 5 && price <= 29, "preço da peça: " + price);
        }
        SWVillagers.Memory memory = villager.getAttached(SWVillagers.MEMORY);
        helper.assertTrue(memory != null && "revolver_piece".equals(memory.rerolling().get("0")) && "revolver_piece".equals(memory.rerolling().get("1")),
                "as duas posições se refazem: " + memory);
        MerchantOffer first = offers.get(0);
        villager.notifyTrade(first);
        MerchantOffer fresh = villager.getOffers().get(0);
        helper.assertTrue(fresh != first, "depois da troca vem outra peça");
        helper.assertTrue(parts.contains(id(fresh.getResult())), "a nova também é peça de revólver");
        helper.assertValueEqual(fresh.getUses(), 1, "a nova já vem com a troca contada");
        helper.assertTrue(fresh.isOutOfStock(), "e esgotada até o aldeão repor");
        villager.discard();
        helper.succeed();
    }

    /** O mapa de veio: travado, com o X no veio, o nome do mineral, e cada veio vendido uma vez só. */
    @GameTest(maxTicks = 1)
    public void oreveinMapPointsAtAVein(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Villager villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.MOB_SUMMONED);
        helper.assertTrue(villager != null, "deveria criar o aldeão");
        villager.setPos(Vec3.atCenterOf(FAR));
        Identifier mineral = Steelworks.id("banded_iron");
        MineralVein vein = new MineralVein(new ColumnPos(FAR.getX() + 40, FAR.getZ() - 30), mineral, 8);
        Minerals.get(level).addVein(vein);
        try {
            List<MineralVein> found = SWVillagers.findVeinsForVillager(level, FAR, SWVillagers.SEARCH_RADIUS, List.of());
            helper.assertValueEqual(found.size(), 1, "só o veio da prova perto");
            SWVillagers.Generated generated = SWVillagers.OREVEIN_MAP.generate(villager, null, villager.getRandom());
            helper.assertTrue(generated != null, "deveria vender o mapa");
            helper.assertValueEqual(generated.reroll(), "orevein_map", "o mapa se refaz depois da troca");
            MerchantOffer offer = generated.offer();
            ItemStack map = offer.getResult();
            helper.assertTrue(map.is(Items.FILLED_MAP), "é um mapa");
            helper.assertTrue(map.has(DataComponents.MAP_ID), "o mapa tem dados");
            helper.assertValueEqual(key(map.get(DataComponents.ITEM_NAME)), "item.industrialnexus.map_orevein", "nome do mapa");
            ItemLore lore = map.get(DataComponents.LORE);
            helper.assertTrue(lore != null && key(lore.lines().getFirst()).equals("mineral.industrialnexus.banded_iron"), "o mineral na descrição");
            MapDecorations decorations = map.get(DataComponents.MAP_DECORATIONS);
            helper.assertTrue(decorations != null && decorations.decorations().size() == 1, "um X no mapa");
            MapDecorations.Entry x = decorations.decorations().values().iterator().next();
            helper.assertTrue(x.x() == vein.pos().x() && x.z() == vein.pos().z(), "o X fica no centro do veio");
            int price = offer.getItemCostA().count();
            helper.assertTrue(offer.getItemCostA().item().value() == Items.EMERALD && price >= 8 && price <= 15, "preço do mapa: " + price);
            helper.assertTrue(offer.getItemCostB().map(c -> c.item().value() == Items.COMPASS).orElse(false), "e uma bússola");
            helper.assertValueEqual(offer.getMaxUses(), 1, "um mapa por vez");
            helper.assertValueEqual(offer.getXp(), 30, "experiência do mapa");
            SWVillagers.Memory memory = villager.getAttached(SWVillagers.MEMORY);
            helper.assertTrue(memory != null && memory.mappedVeins().contains(vein.pos().toLong()), "o veio vendido fica anotado");
            helper.assertTrue(SWVillagers.OREVEIN_MAP.generate(villager, null, villager.getRandom()) == null, "o mesmo veio não se vende duas vezes");
        } finally {
            Minerals.get(level).removeVein(vein);
            villager.discard();
        }
        helper.succeed();
    }

    /** O presente ao herói, o baú das casas e as casas nas aldeias. */
    @GameTest(maxTicks = 1)
    public void giftsChestAndHouses(GameTestHelper helper) throws ReflectiveOperationException {
        ServerLevel level = helper.getLevel();
        // o presente: a tabela do IE e o mixin que a escolhe
        Villager villager = villager(helper, SWVillagers.GUNSMITH, 1);
        Method lootTableToThrow = GiveGiftToHero.class.getDeclaredMethod("getLootTableToThrow", Villager.class);
        lootTableToThrow.setAccessible(true);
        @SuppressWarnings("unchecked")
        ResourceKey<LootTable> gift = (ResourceKey<LootTable>) lootTableToThrow.invoke(null, villager);
        helper.assertValueEqual(gift.identifier(), Steelworks.id("gameplay/hero_of_the_village/gunsmith"), "presente do espingardeiro");
        LootParams giftParams = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, villager.position())
                .withParameter(LootContextParams.THIS_ENTITY, villager).create(LootContextParamSets.GIFT);
        List<ItemStack> gifts = level.getServer().reloadableRegistries().getLootTable(gift).getRandomItems(giftParams);
        helper.assertValueEqual(gifts.size(), 1, "um presente");
        helper.assertTrue(Set.of("bullet_silver", "bullet_dragons_breath", "bullet_homing", "toolupgrade_revolver_magazine").contains(id(gifts.getFirst())),
                "presente fora da lista: " + id(gifts.getFirst()));
        villager.discard();
        for (String name : SWVillagers.PROFESSIONS) {
            LootTable table = level.getServer().reloadableRegistries().getLootTable(
                    ResourceKey.create(Registries.LOOT_TABLE, Steelworks.id("gameplay/hero_of_the_village/" + name)));
            helper.assertTrue(table != LootTable.EMPTY, "falta o presente de " + name);
        }
        // o baú: quatro sorteios
        LootTable chest = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Steelworks.id("chests/engineers_house")));
        helper.assertTrue(chest != LootTable.EMPTY, "falta o baú das casas");
        List<ItemStack> loot = new ArrayList<>(chest.getRandomItems(new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO)).create(LootContextParamSets.CHEST)));
        helper.assertTrue(!loot.isEmpty() && loot.stream().allMatch(stack -> !stack.isEmpty()), "o baú deveria ter coisas: " + loot);
        // as casas: na lista de casas de cada aldeia, com os blocos do Nexus dentro
        var pools = level.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL);
        for (String biome : SWVillagers.BIOMES) {
            StructureTemplatePool pool = pools.getValue(Identifier.withDefaultNamespace("village/" + biome + "/houses"));
            helper.assertTrue(pool != null, "falta a lista de casas de " + biome);
            for (String name : SWVillagers.PROFESSIONS) {
                String location = Steelworks.id("village/houses/" + biome + "_" + name).toString();
                long count = ((net.industrialnexus.nexus.mixin.StructureTemplatePoolAccessor) pool).industrialnexus$getTemplates().stream()
                        .filter(element -> element.toString().contains(location)).count();
                helper.assertValueEqual(count, 1L, location + " na lista de " + biome);
                StructureTemplate template = level.getServer().getStructureTemplateManager().get(Identifier.parse(location)).orElse(null);
                helper.assertTrue(template != null, "falta a casa " + location);
            }
        }
        StructureTemplate engineer = level.getServer().getStructureTemplateManager().get(Steelworks.id("village/houses/plains_engineer")).orElseThrow();
        helper.assertValueEqual(engineer.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), SWBlocks.TURNTABLE.get()).size(), 1, "o torno da casa do engenheiro");
        var crates = engineer.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), SWBlocks.CRATE.get());
        helper.assertValueEqual(crates.size(), 2, "os caixotes da casa do engenheiro");
        for (StructureTemplate.StructureBlockInfo crate : crates)
            helper.assertValueEqual(crate.nbt() == null ? "" : crate.nbt().getStringOr("LootTable", ""), "industrialnexus:chests/engineers_house", "o baú do caixote");
        StructureTemplate gunsmith = level.getServer().getStructureTemplateManager().get(Steelworks.id("village/houses/plains_gunsmith")).orElseThrow();
        var benches = gunsmith.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), SWBlocks.ENGINEERS_WORKBENCH.get());
        helper.assertValueEqual(benches.size(), 2, "as duas peças da prancheta");
        helper.assertValueEqual(benches.stream().filter(info -> info.state().getValue(WorkbenchBlock.DUMMY)).count(), 1L, "uma das peças é a de enfeite");
        helper.succeed();
    }
}
