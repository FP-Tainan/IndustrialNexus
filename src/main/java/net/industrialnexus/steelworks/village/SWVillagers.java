package net.industrialnexus.steelworks.village;

import com.google.common.collect.ImmutableSet;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.industrialnexus.nexus.mixin.StructureTemplatePoolAccessor;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.WorkbenchBlock;
import net.industrialnexus.steelworks.item.RailgunItem;
import net.industrialnexus.steelworks.item.RevolverItem;
import net.industrialnexus.steelworks.item.RevolverPerk;
import net.industrialnexus.steelworks.item.RevolverPerks;
import net.industrialnexus.steelworks.mineral.MineralVein;
import net.industrialnexus.steelworks.mineral.Minerals;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Fatia 8q: os aldeões do IE ({@code common/world/Villages}). Quatro profissões com o bloco de trabalho delas — o
 * engenheiro estrutural na mesa giratória, o mecânico na bancada de trabalho do engenheiro, o eletricista na bancada de
 * circuitos e o espingardeiro na prancheta do engenheiro —, as trocas do IE por nível, as casas nas cinco aldeias e o
 * presente ao herói da aldeia. O alfaiate (estandarte de shader, sacos de shader) espera os shaders.
 *
 * <p>Na 26.4 as trocas viraram dados ({@code trade_set}), mas três das do IE não cabem lá: a que sorteia uma entre
 * várias de custos diferentes, a peça de revólver com qualidades sorteadas e o mapa de veio mineral. Então elas ficam em
 * código, como no IE: o {@code VillagerMixin} chama {@link #addTrades} no lugar das trocas por dados, e o
 * {@code AbstractVillagerMixin} chama {@link #onTrade} depois de cada troca (o {@code TradeWithVillagerEvent}).
 */
public final class SWVillagers {
    public static final List<String> PROFESSIONS = List.of("engineer", "machinist", "electrician", "gunsmith");
    /** As aldeias que ganham as casas ({@code onTagsUpdated}). */
    public static final List<String> BIOMES = List.of("plains", "snowy", "savanna", "desert", "taiga");

    public static final ResourceKey<PoiType> POI_CRAFTING_TABLE = poi("engineers_crafting_table");
    public static final ResourceKey<PoiType> POI_TURNTABLE = poi("turntable");
    public static final ResourceKey<PoiType> POI_CIRCUIT_TABLE = poi("circuit_table");
    public static final ResourceKey<PoiType> POI_WORKBENCH = poi("engineers_workbench");

    public static final ResourceKey<VillagerProfession> ENGINEER = profession("engineer");
    public static final ResourceKey<VillagerProfession> MACHINIST = profession("machinist");
    public static final ResourceKey<VillagerProfession> ELECTRICIAN = profession("electrician");
    public static final ResourceKey<VillagerProfession> GUNSMITH = profession("gunsmith");

    /**
     * O que o IE guarda nos dados persistentes do aldeão: quais ofertas se refazem depois de cada troca
     * ({@code immersiveengineering:randomized_offers}, posição → nome da função) e os veios que ele já vendeu em mapa
     * ({@code immersiveengineering:mapped_veins}).
     */
    public record Memory(Map<String, String> rerolling, List<Long> mappedVeins) {
        public static final Memory EMPTY = new Memory(Map.of(), List.of());
        public static final Codec<Memory> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("randomized_offers", Map.of()).forGetter(Memory::rerolling),
                Codec.LONG.listOf().optionalFieldOf("mapped_veins", List.of()).forGetter(Memory::mappedVeins)
        ).apply(i, Memory::new));
    }

    public static final AttachmentType<Memory> MEMORY = AttachmentRegistry.createPersistent(Steelworks.id("villager_memory"), Memory.CODEC);

    /** Uma oferta pronta e, se ela se refaz depois de cada troca, o nome da função que a refaz. */
    public record Generated(MerchantOffer offer, @Nullable String reroll) {
    }

    /** {@code ItemListing}, com quem está trocando (a sorte dele conta na peça de revólver). */
    @FunctionalInterface
    public interface Listing {
        @Nullable Generated generate(AbstractVillager trader, @Nullable Player player, RandomSource random);
    }

    /** {@code TradeOutline}: os quatro jeitos de trocar por esmeralda. */
    public enum Outline {
        /** Ele compra {@code price} do item por uma esmeralda. */
        SELL_FOR_ONE_EMERALD,
        /** Ele compra um do item por {@code price} esmeraldas. */
        SELL_FOR_MANY_EMERALDS,
        /** Ele vende {@code price} do item por uma esmeralda. */
        BUY_FOR_ONE_EMERALD,
        /** Ele vende um do item por {@code price} esmeraldas. */
        BUY_FOR_MANY_EMERALDS;

        MerchantOffer offer(ItemStack stack, int price, int maxUses, int xp, float priceMultiplier) {
            return switch (this) {
                case SELL_FOR_ONE_EMERALD -> new MerchantOffer(new ItemCost(stack.getItem(), price), new ItemStack(Items.EMERALD), maxUses, xp, priceMultiplier);
                case SELL_FOR_MANY_EMERALDS -> new MerchantOffer(new ItemCost(stack.getItem()), new ItemStack(Items.EMERALD, price), maxUses, xp, priceMultiplier);
                case BUY_FOR_ONE_EMERALD -> new MerchantOffer(new ItemCost(Items.EMERALD), stack.copyWithCount(price), maxUses, xp, priceMultiplier);
                case BUY_FOR_MANY_EMERALDS -> new MerchantOffer(new ItemCost(Items.EMERALD, price), stack.copy(), maxUses, xp, priceMultiplier);
            };
        }
    }

    /** {@code TradeListing}: um item, o preço, quantas vezes, a experiência e quanto a fama mexe no preço (0,05 de base). */
    public record TradeListing(Outline outline, Supplier<ItemStack> item, int price, int maxUses, int xp, float priceMultiplier) implements Listing {
        TradeListing(Outline outline, Supplier<ItemStack> item, int price, int maxUses, int xp) {
            this(outline, item, price, maxUses, xp, 0.05F);
        }

        TradeListing multiplier(float priceMultiplier) {
            return new TradeListing(this.outline, this.item, this.price, this.maxUses, this.xp, priceMultiplier);
        }

        @Override
        public Generated generate(AbstractVillager trader, @Nullable Player player, RandomSource random) {
            return new Generated(this.outline.offer(this.item.get(), this.price, this.maxUses, this.xp, this.priceMultiplier), null);
        }
    }

    /** {@code BasicItemListing} do NeoForge: dois custos e o resultado, como estão. */
    public record BasicListing(Supplier<ItemStack> cost, Supplier<ItemStack> cost2, Supplier<ItemStack> result, int maxUses, int xp,
                               float priceMultiplier) implements Listing {
        @Override
        public Generated generate(AbstractVillager trader, @Nullable Player player, RandomSource random) {
            ItemStack a = this.cost.get(), b = this.cost2.get();
            return new Generated(new MerchantOffer(new ItemCost(a.getItem(), a.getCount()),
                    b.isEmpty() ? Optional.empty() : Optional.of(new ItemCost(b.getItem(), b.getCount())),
                    this.result.get(), this.maxUses, this.xp, this.priceMultiplier), null);
        }
    }

    /** {@code GroupedListing}: uma das trocas, sorteada. */
    public record GroupedListing(List<Listing> listings) implements Listing {
        @Override
        public @Nullable Generated generate(AbstractVillager trader, @Nullable Player player, RandomSource random) {
            return this.listings.get(random.nextInt(this.listings.size())).generate(trader, player, random);
        }
    }

    /** A função de uma oferta que se refaz ({@code RerollingItemListing.GenerateOffer}). */
    @FunctionalInterface
    public interface OfferFunction {
        @Nullable MerchantOffer generate(AbstractVillager trader, @Nullable Player player, RandomSource random);
    }

    private static final Map<String, OfferFunction> OFFER_FUNCTIONS = new HashMap<>();

    /** {@code RerollingItemListing}: a oferta é feita de novo, com uma troca já contada, depois de cada troca. */
    public record RerollingListing(String functionKey) implements Listing {
        static RerollingListing register(String key, OfferFunction function) {
            OFFER_FUNCTIONS.put(key, function);
            return new RerollingListing(key);
        }

        @Override
        public @Nullable Generated generate(AbstractVillager trader, @Nullable Player player, RandomSource random) {
            MerchantOffer offer = OFFER_FUNCTIONS.get(this.functionKey).generate(trader, player, random);
            return offer == null ? null : new Generated(offer, this.functionKey);
        }
    }

    /** {@code RevolverPieceForEmeralds}: um cano, um tambor ou um cão, com qualidades sorteadas pela sorte de quem troca. */
    public static final RerollingListing REVOLVER_PIECE = RerollingListing.register("revolver_piece", (trader, player, random) -> {
        int part = random.nextInt(3);
        ItemStack stack = stack(part == 0 ? "gunpart_barrel" : part == 1 ? "gunpart_drum" : "gunpart_hammer").get();
        float luck = player == null ? 0.0F : player.getLuck();
        Map<RevolverPerk, Double> perks = RevolverPerk.generateSet(random, luck);
        stack.set(SWComponents.REVOLVER_PERKS.get(), new RevolverPerks(perks));
        int tier = Math.max(1, RevolverPerk.rarityTier(perks));
        return new MerchantOffer(new ItemCost(Items.EMERALD, 5 * tier + random.nextInt(5)), stack, 1, 45, 0.25F);
    });

    /** {@code OreveinMapForEmeralds.SEARCH_RADIUS}. */
    public static final int SEARCH_RADIUS = 256;

    /**
     * {@code OreveinMapForEmeralds}: um mapa travado com um X vermelho num veio mineral a até 256 blocos que ele ainda não
     * vendeu (um dos dez mais raros); o nome do mineral vai na descrição. Sem veio, nada.
     */
    public static final RerollingListing OREVEIN_MAP = RerollingListing.register("orevein_map", (trader, player, random) -> {
        if (!(trader.level() instanceof ServerLevel level)) return null;
        Memory memory = trader.getAttachedOrElse(MEMORY, Memory.EMPTY);
        List<Long> sold = new ArrayList<>(memory.mappedVeins());
        List<MineralVein> veins = findVeinsForVillager(level, trader.blockPosition(), SEARCH_RADIUS, sold);
        if (veins.isEmpty()) return null;
        MineralVein vein = veins.get(random.nextInt(Math.min(10, veins.size())));
        sold.add(vein.pos().toLong());
        trader.setAttached(MEMORY, new Memory(memory.rerolling(), List.copyOf(sold)));
        BlockPos pos = new BlockPos(vein.pos().x(), 64, vein.pos().z());
        ItemStack selling = MapItem.create(level, pos.getX(), pos.getZ(), (byte) 1, true, true);
        lockMap(selling, level);
        MapItemSavedData.addTargetDecoration(selling, pos, "ie:coresample_treasure", MapDecorationTypes.RED_X);
        selling.set(DataComponents.ITEM_NAME, Component.translatable("item." + Steelworks.MODID + ".map_orevein"));
        selling.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable(SWRecipes.MineralMix.translationKey(vein.mineralId())))));
        return new MerchantOffer(new ItemCost(Items.EMERALD, 8 + random.nextInt(8)), Optional.of(new ItemCost(Items.COMPASS)), selling, 0, 1, 30, 0.5F);
    });

    /** As trocas de cada profissão, do nível 1 ao 5 ({@code Villages.Events.registerTrades}). */
    private static final Map<ResourceKey<VillagerProfession>, List<List<Listing>>> TRADES = new LinkedHashMap<>();

    static {
        TRADES.put(ENGINEER, List.of(
                List.of(sell1("treated_wood_horizontal", 6, 16, 2), buy1("treated_scaffold", 6, 16, 1), sell1("balloon", 2, 12, 2)),
                List.of(buy1("steel_scaffolding", 4, 12, 5), buy1("steel_catwalk", 4, 12, 5), buy1("aluminum_scaffolding", 4, 12, 5),
                        buy1("aluminum_catwalk", 4, 12, 5)),
                List.of(new BasicListing(stack("connector_structural"), stack("wire_coil_rope"), () -> new ItemStack(Items.EMERALD), 16, 20, 0.05F),
                        sell1("concrete", 6, 12, 15), buy1("concrete_leaded", 4, 16, 10)),
                List.of(sell1("insulating_glass", 4, 16, 30), sell1("clinker_brick", 8, 16, 10), OREVEIN_MAP),
                List.of(sell1("duroplast", 4, 16, 30), OREVEIN_MAP)));
        TRADES.put(MACHINIST, List.of(
                List.of(sell1("coke", 8, 16, 2), buyMany("hammer", 1, 4, 5), buyMany(blueprint("components"), 4, 3, 5).multiplier(0.2F)),
                List.of(new TradeListing(Outline.SELL_FOR_ONE_EMERALD, () -> new ItemStack(Items.COPPER_INGOT), 4, 12, 10),
                        buyMany("component_iron", 2, 12, 5), buyMany("basic_engineering", 4, 12, 5)),
                List.of(sell1("ingot_steel", 3, 12, 20), buyMany("component_steel", 3, 12, 10), buyMany("light_engineering", 4, 12, 10),
                        buyMany("fluid_pipe", 2, 12, 10)),
                List.of(buyMany("heavy_engineering", 5, 12, 15), buyMany("conveyor_basic", 2, 12, 15), sellMany("generator_block", 4, 12, 30),
                        sellMany("radiator_block", 4, 12, 30)),
                List.of(buyMany("drillhead_steel", 24, 3, 30).multiplier(0.2F), buyMany("grindingdisk", 24, 3, 30).multiplier(0.2F))));
        TRADES.put(ELECTRICIAN, List.of(
                List.of(buy1("wire_copper", 4, 16, 2), sell1("wire_coil_copper", 2, 16, 1), buyMany("cutter", 2, 12, 1).multiplier(0.2F)),
                List.of(sell1("wire_electrum", 6, 12, 10), sell1("wire_aluminum", 6, 12, 10), buyMany("electric_lantern", 4, 12, 5)),
                List.of(buyMany("armor_faraday_boots", 4, 3, 15).multiplier(0.2F), buyMany("armor_faraday_helmet", 5, 3, 15).multiplier(0.2F),
                        buyMany("armor_faraday_chestplate", 9, 3, 15).multiplier(0.2F), buyMany("armor_faraday_leggings", 7, 3, 15).multiplier(0.2F)),
                List.of(sell1("light_bulb", 3, 12, 30), buyMany("component_electronic", 4, 16, 15), sellMany("fluorescent_tube", 16, 8, 30)),
                List.of(buyMany("electron_tube", 8, 12, 30), buyMany("large_tesla_coil", 24, 12, 30))));
        TRADES.put(GUNSMITH, List.of(
                List.of(new TradeListing(Outline.SELL_FOR_ONE_EMERALD, () -> new ItemStack(Items.GUNPOWDER), 4, 12, 2),
                        buyMany("gunpowder_barrel", 3, 16, 1), buyMany(blueprint("bullet"), 4, 3, 5).multiplier(0.2F)),
                List.of(new TradeListing(Outline.SELL_FOR_MANY_EMERALDS, () -> new ItemStack(Items.TARGET), 2, 12, 10),
                        new GroupedListing(List.of(
                                ammo("empty_casing", 4, "bullet_casull", 5),
                                ammo("empty_casing", 4, "bullet_silver", 5),
                                ammo("empty_shell", 4, "bullet_buckshot", 5)))),
                List.of(buyMany(blueprint("specialBullet"), 12, 3, 20).multiplier(0.2F),
                        new GroupedListing(List.of(sell1("empty_casing", 8, 16, 20), sell1("empty_shell", 8, 16, 20), REVOLVER_PIECE))),
                List.of(ammo("empty_casing", 2, "bullet_he", 15), ammo("empty_shell", 2, "bullet_flare", 15), REVOLVER_PIECE),
                List.of(REVOLVER_PIECE, REVOLVER_PIECE)));
    }

    private SWVillagers() {
    }

    private static ResourceKey<PoiType> poi(String name) {
        return ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, Steelworks.id(name));
    }

    private static ResourceKey<VillagerProfession> profession(String name) {
        return ResourceKey.create(Registries.VILLAGER_PROFESSION, Steelworks.id(name));
    }

    /** Um item do Steelworks pelo nome (o mesmo id que a prova confere que existe). */
    public static Supplier<ItemStack> stack(String id) {
        return () -> new ItemStack(BuiltInRegistries.ITEM.getValue(Steelworks.id(id)));
    }

    private static Supplier<ItemStack> blueprint(String category) {
        return () -> {
            ItemStack stack = stack("engineers_blueprint").get();
            stack.set(SWComponents.BLUEPRINT.get(), category);
            return stack;
        };
    }

    private static TradeListing sell1(String id, int price, int maxUses, int xp) {
        return new TradeListing(Outline.SELL_FOR_ONE_EMERALD, stack(id), price, maxUses, xp);
    }

    private static TradeListing sellMany(String id, int price, int maxUses, int xp) {
        return new TradeListing(Outline.SELL_FOR_MANY_EMERALDS, stack(id), price, maxUses, xp);
    }

    private static TradeListing buy1(String id, int price, int maxUses, int xp) {
        return new TradeListing(Outline.BUY_FOR_ONE_EMERALD, stack(id), price, maxUses, xp);
    }

    private static TradeListing buyMany(String id, int price, int maxUses, int xp) {
        return buyMany(stack(id), price, maxUses, xp);
    }

    private static TradeListing buyMany(Supplier<ItemStack> item, int price, int maxUses, int xp) {
        return new TradeListing(Outline.BUY_FOR_MANY_EMERALDS, item, price, maxUses, xp);
    }

    /** Duas esmeraldas e cápsulas vazias por balas prontas, doze vezes. */
    private static BasicListing ammo(String casing, int count, String bullet, int xp) {
        return new BasicListing(() -> new ItemStack(Items.EMERALD, 2), () -> stack(casing).get().copyWithCount(count),
                () -> stack(bullet).get().copyWithCount(count), 12, xp, 0.05F);
    }

    /** As trocas da profissão no nível (1 a 5), ou nada se não for uma do Steelworks. */
    public static @Nullable List<Listing> listings(Holder<VillagerProfession> profession, int level) {
        for (Map.Entry<ResourceKey<VillagerProfession>, List<List<Listing>>> entry : TRADES.entrySet()) {
            if (profession.is(entry.getKey())) return level >= 1 && level <= 5 ? entry.getValue().get(level - 1) : List.of();
        }
        return null;
    }

    /**
     * {@code Villager.updateTrades} para as profissões do Steelworks: duas trocas diferentes sorteadas da lista do nível
     * (o {@code addOffersFromItemListings} da 1.21.1). Devolve se a profissão era uma destas.
     */
    public static boolean addTrades(Villager villager) {
        List<Listing> listings = listings(villager.getVillagerData().profession(), villager.getVillagerData().level());
        if (listings == null) return false;
        MerchantOffers offers = villager.getOffers();
        List<Listing> left = new ArrayList<>(listings);
        RandomSource random = villager.getRandom();
        int added = 0;
        while (added < 2 && !left.isEmpty()) {
            Generated generated = left.remove(random.nextInt(left.size())).generate(villager, villager.getTradingPlayer(), random);
            if (generated == null) continue;
            // o IE anota a posição antes de saber se a oferta veio; aqui só a que entrou na lista (veja a nota da 8q)
            if (generated.reroll() != null) {
                Memory memory = villager.getAttachedOrElse(MEMORY, Memory.EMPTY);
                Map<String, String> rerolling = new HashMap<>(memory.rerolling());
                rerolling.put(String.valueOf(offers.size()), generated.reroll());
                villager.setAttached(MEMORY, new Memory(Map.copyOf(rerolling), memory.mappedVeins()));
            }
            offers.add(generated.offer());
            added++;
        }
        return true;
    }

    /** {@code onTrade}: a oferta que se refaz troca de lugar com uma nova, com uma troca já contada. */
    public static void onTrade(AbstractVillager villager, MerchantOffer offer) {
        if (villager.level().isClientSide()) return;
        Memory memory = villager.getAttached(MEMORY);
        if (memory == null) return;
        MerchantOffers offers = villager.getOffers();
        int index = offers.indexOf(offer);
        String key = memory.rerolling().get(String.valueOf(index));
        if (key == null) return;
        MerchantOffer fresh = OFFER_FUNCTIONS.get(key).generate(villager, villager.getTradingPlayer(), villager.getRandom());
        // sem veio novo por perto, o IE quebra aqui; a oferta velha fica, já gasta
        if (fresh == null) return;
        fresh.increaseUses();
        offers.set(index, fresh);
    }

    /** {@code ExcavatorHandler.findVeinsForVillager}: os veios no raio que ele ainda não vendeu, dos mais raros aos comuns. */
    public static List<MineralVein> findVeinsForVillager(ServerLevel level, BlockPos villagerPos, long radius, List<Long> excluded) {
        long radiusSq = radius * radius;
        return Minerals.get(level).veins().stream()
                .filter(vein -> vein.mineral() != null)
                .filter(vein -> !excluded.contains(vein.pos().toLong()))
                .filter(vein -> {
                    long dx = vein.pos().x() - villagerPos.getX(), dz = vein.pos().z() - villagerPos.getZ();
                    return dx * dx + dz * dz < radiusSq;
                })
                .sorted(Comparator.comparingInt(vein -> vein.mineral().weight()))
                .collect(Collectors.toList());
    }

    /** {@code MapItem.lockMap}, que na 26.4 é privado: uma cópia travada dos dados do mapa, com número novo. */
    private static void lockMap(ItemStack map, ServerLevel level) {
        MapItemSavedData data = MapItem.getSavedData(map, level);
        if (data == null) return;
        MapId id = level.getFreeMapId();
        level.setMapData(id, data.locked());
        map.set(DataComponents.MAP_ID, id);
    }

    /** O presente ao herói da aldeia ({@code Villages.init}), ou nada se a profissão não é do Steelworks. */
    public static @Nullable ResourceKey<LootTable> heroGift(Holder<VillagerProfession> profession) {
        for (String name : PROFESSIONS) {
            if (profession.is(profession(name)))
                return ResourceKey.create(Registries.LOOT_TABLE, Steelworks.id("gameplay/hero_of_the_village/" + name));
        }
        return null;
    }

    public static void register() {
        BluprintzLootFunction.register();
        registerPoi(POI_CRAFTING_TABLE, SWBlocks.ENGINEERS_CRAFTING_TABLE.get());
        registerPoi(POI_TURNTABLE, SWBlocks.TURNTABLE.get());
        registerPoi(POI_CIRCUIT_TABLE, SWBlocks.CIRCUIT_TABLE.get());
        registerPoi(POI_WORKBENCH, SWBlocks.ENGINEERS_WORKBENCH.get());
        registerProfession(ENGINEER, POI_TURNTABLE, SoundEvents.VILLAGER_WORK_MASON);
        registerProfession(MACHINIST, POI_CRAFTING_TABLE, SoundEvents.VILLAGER_WORK_TOOLSMITH);
        registerProfession(ELECTRICIAN, POI_CIRCUIT_TABLE, RailgunItem.SPARK);
        registerProfession(GUNSMITH, POI_WORKBENCH, RevolverItem.RELOAD);
        ServerLifecycleEvents.SERVER_STARTING.register(SWVillagers::addHouses);
    }

    /** {@code createPOI(assembleStates(block))}: um aldeão por bloco, só a peça principal dos de duas peças. */
    private static void registerPoi(ResourceKey<PoiType> key, Block block) {
        Set<BlockState> states = block.getStateDefinition().getPossibleStates().stream()
                .filter(state -> !state.hasProperty(WorkbenchBlock.DUMMY) || !state.getValue(WorkbenchBlock.DUMMY))
                .collect(ImmutableSet.toImmutableSet());
        PoiTypes.register(key, states, 1, 1);
    }

    private static void registerProfession(ResourceKey<VillagerProfession> key, ResourceKey<PoiType> poi, SoundEvent sound) {
        Registry.register(BuiltInRegistries.VILLAGER_PROFESSION, key, new VillagerProfession(
                Component.translatable("entity." + key.identifier().getNamespace() + ".villager." + key.identifier().getPath()),
                holder -> holder.is(poi), holder -> holder.is(poi), ImmutableSet.<Item>of(), ImmutableSet.<Block>of(), sound,
                Int2ObjectMaps.emptyMap()));
    }

    /** {@code addToPool}: cada casa entra na lista de casas da aldeia do bioma, com peso 1. */
    private static void addHouses(MinecraftServer server) {
        Registry<StructureTemplatePool> pools = server.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL);
        for (String biome : BIOMES) {
            StructureTemplatePool pool = pools.getValue(Identifier.withDefaultNamespace("village/" + biome + "/houses"));
            if (pool == null) continue;
            StructureTemplatePoolAccessor access = (StructureTemplatePoolAccessor) pool;
            List<Pair<StructurePoolElement, Integer>> raw = new ArrayList<>(access.industrialnexus$getRawTemplates());
            for (String type : PROFESSIONS) {
                String location = Steelworks.id("village/houses/" + biome + "_" + type).toString();
                if (access.industrialnexus$getTemplates().stream().anyMatch(e -> e.toString().contains(location))) continue;
                SinglePoolElement element = StructurePoolElement.single(location).apply(StructureTemplatePool.Projection.RIGID);
                raw.add(Pair.of(element, 1));
                access.industrialnexus$getTemplates().add(element);
            }
            access.industrialnexus$setRawTemplates(raw);
        }
    }
}
