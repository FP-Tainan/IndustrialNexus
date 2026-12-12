package net.industrialnexus.steelworks;

import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.industrialnexus.steelworks.block.PreheaterBlock;
import net.industrialnexus.steelworks.item.BlueprintItem;
import net.industrialnexus.steelworks.network.BlueprintRecipesPayload;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.ImprovedBlastFurnaceBlockEntity;
import net.industrialnexus.steelworks.block.entity.CrusherBlockEntity;
import net.industrialnexus.steelworks.block.entity.SheetmetalTankBlockEntity;
import net.industrialnexus.steelworks.block.entity.SiloBlockEntity;
import net.industrialnexus.steelworks.block.entity.PreheaterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.industrialnexus.steelworks.block.CapacitorBlock;
import net.industrialnexus.steelworks.block.entity.CapacitorBlockEntity;
import net.industrialnexus.steelworks.block.entity.DynamoBlockEntity;
import net.industrialnexus.steelworks.block.entity.FurnaceHeaterBlockEntity;
import net.industrialnexus.steelworks.block.entity.ThermoelectricBlockEntity;
import net.industrialnexus.steelworks.block.entity.CokeOvenBlockEntity;
import net.industrialnexus.steelworks.block.entity.StoneMultiblockBlockEntity;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.industrialnexus.steelworks.registry.SWEntities;
import net.minecraft.server.packs.PackType;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.Wires;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import org.slf4j.Logger;

import java.util.List;

/**
 * Steelworks: porte do Immersive Engineering 12.4.2 (BluSunrize e Damien A.W. Hazard) para o Industrial Nexus.
 * O plano em fatias está em {@code docs/STEELWORKS.md}.
 */
public final class Steelworks implements ModInitializer {
    public static final String MODID = "industrialnexus";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    /** Geração de mundo: os veios minerais da escavadeira (o posicionamento fica em data/industrialnexus/worldgen). */
    public static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.feature.Feature>> FEATURES =
            DeferredRegister.create(Registries.FEATURE_TYPE, MODID);

    static {
        FEATURES.register("mineral_vein", () -> net.industrialnexus.steelworks.mineral.MineralVeinFeature.CODEC);
    }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("steelworks", () -> FabricCreativeModeTab.builder()
            .title(Component.translatable("itemGroup.industrialnexus.steelworks"))
            .icon(() -> new ItemStack(SWItems.BLOCK_ITEMS.get("coke_brick").get()))
            .displayItems((params, output) -> SWItems.creativeOrder().forEach(entry -> {
                // a planta entra uma vez por categoria, como no IE ({@code fillCreativeTab})
                if (entry.get() instanceof BlueprintItem blueprint) BlueprintItem.CATEGORIES.forEach(c -> output.accept(BlueprintItem.typed(blueprint, c)));
                else output.accept(entry.get());
                // a esteira que aceita tampa vem também coberta de andaime de aço ({@code ConveyorBlock.fillCreativeTab})
                if (entry.get() instanceof net.minecraft.world.item.BlockItem item
                        && item.getBlock() instanceof net.industrialnexus.steelworks.block.conveyor.ConveyorBlock conveyor && conveyor.acceptsCovers()) {
                    output.accept(net.industrialnexus.steelworks.block.conveyor.ConveyorCovers.covered(item, SWBlocks.SCAFFOLDING.get("steel_scaffolding").get()));
                }
            }))
            .build());

    /** Veios do IE ({@code IEServerConfig.Ores.VeinType}); o chumbo e o urânio já nascem pelo Industrial Core. */
    private static final List<String> ORE_VEINS = List.of("bauxite", "silver", "nickel", "deep_nickel");

    /**
     * Sementes de cânhamo na grama ({@code loot_modifiers/hemp_from_*}): 10% de chance, menos quando se corta com
     * tesoura, que aí a grama cai inteira.
     */
    private static final String HEMP_FROM_GRASS = """
            {
              "rolls": 1,
              "condition": {
                "type": "minecraft:all_of",
                "terms": [
                  { "type": "minecraft:random_chance", "chance": 0.1 },
                  { "type": "minecraft:inverted", "term": "minecraft:tool/can_shear" }
                ]
              },
              "entries": [ { "type": "minecraft:item", "name": "industrialnexus:hemp_seeds" } ]
            }""";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    @Override
    public void onInitialize() {
        SWComponents.COMPONENTS.register();
        net.industrialnexus.steelworks.fluid.SWFluids.FLUIDS.register();
        SWBlocks.BLOCKS.register();
        SWEntities.ENTITIES.register(); // antes dos itens: os carrinhos dizem que entidade põem
        SWItems.ITEMS.register();
        SWBlockEntities.BLOCK_ENTITIES.register();
        SWMenus.MENUS.register();
        net.industrialnexus.steelworks.effect.SWEffects.init();
        // fatia 8s: os atributos dos illagers do IE
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(SWEntities.FUSILIER.get(),
                net.industrialnexus.steelworks.entity.illager.Fusilier.createAttributes());
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(SWEntities.COMMANDO.get(),
                net.industrialnexus.steelworks.entity.illager.Commando.createAttributes());
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(SWEntities.BULWARK.get(),
                net.industrialnexus.steelworks.entity.illager.Bulwark.createAttributes());
        net.industrialnexus.steelworks.entity.illager.RevolverPerkLootFunction.register();
        // a serragem pega fogo e o espalha como a lã ({@code SawdustBlock} do IE: 60 e 60)
        net.fabricmc.fabric.api.registry.FlammableBlockRegistry.getDefaultInstance().add(SWBlocks.SAWDUST.get(), 60, 60);
        // o barril de pólvora pega fogo como a TNT (getFlammability 100 no IE) e não espalha o fogo
        net.fabricmc.fabric.api.registry.FlammableBlockRegistry.getDefaultInstance().add(SWBlocks.GUNPOWDER_BARREL.get(), 0, 100);
        // as placas usam o bloco-entidade das placas do jogo, que só aceita os blocos que conhece
        for (SWBlocks.SignSet signs : java.util.List.of(SWBlocks.TREATED_WOOD_SIGNS, SWBlocks.STEEL_SIGNS, SWBlocks.ALUMINUM_SIGNS)) {
            net.minecraft.world.level.block.entity.BlockEntityTypes.SIGN.addValidBlock(signs.sign().get());
            net.minecraft.world.level.block.entity.BlockEntityTypes.SIGN.addValidBlock(signs.wall().get());
            net.minecraft.world.level.block.entity.BlockEntityTypes.HANGING_SIGN.addValidBlock(signs.hanging().get());
            net.minecraft.world.level.block.entity.BlockEntityTypes.HANGING_SIGN.addValidBlock(signs.wallHanging().get());
        }
        TABS.register();

        for (SWRecipes.Listener<?, ?> recipes : List.of(SWRecipes.COKE_OVEN, SWRecipes.BLAST_FURNACE, SWRecipes.BLAST_FUEL, SWRecipes.ALLOY,
                SWRecipes.BLUEPRINT, SWRecipes.CRUSHER, SWRecipes.METAL_PRESS, SWRecipes.SAWMILL, SWRecipes.SQUEEZER, SWRecipes.FERMENTER, SWRecipes.REFINERY, SWRecipes.GENERATOR_FUEL,
                SWRecipes.MIXER, SWRecipes.BOTTLING, SWRecipes.ARC_FURNACE, SWRecipes.MINERAL, SWRecipes.CLOCHE, SWRecipes.FERTILIZER)) {
            ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(recipes.id(), recipes);
        }
        SWMultiblocks.init();
        // fatia 8v: a reciclagem do forno a arco, contada na subida do servidor e a cada /reload
        net.industrialnexus.steelworks.recipe.ArcRecycling.init();
        // fatia 8w: a poção líquida — o balde, as receitas de poção do misturador e da envasadora
        net.industrialnexus.steelworks.item.PotionBucketItem.register();
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes.register(net.industrialnexus.steelworks.fluid.SWFluids.POTION.get(),
                new net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributeHandler() {
                    @Override
                    public net.minecraft.network.chat.Component getName(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant variant) {
                        return net.industrialnexus.steelworks.fluid.PotionFluid.name(variant);
                    }
                });
        net.industrialnexus.steelworks.recipe.PotionRecipes.init();
        // as receitas de planta vão ao cliente ao entrar e a cada /reload: a prancheta precisa delas lá
        PayloadTypeRegistry.clientboundPlay().register(BlueprintRecipesPayload.TYPE, BlueprintRecipesPayload.CODEC);
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
            if (ServerPlayNetworking.canSend(player, BlueprintRecipesPayload.TYPE)) {
                ServerPlayNetworking.send(player, new BlueprintRecipesPayload(SWRecipes.BLUEPRINT.loaded()));
            }
        });

        // as misturas minerais também: o testemunho se desenha pelos minérios delas
        // a redoma no cliente: o desenho da planta e as casas de semente, solo e fertilizante dependem das receitas
        PayloadTypeRegistry.clientboundPlay().register(net.industrialnexus.steelworks.network.ClocheRecipesPayload.TYPE,
                net.industrialnexus.steelworks.network.ClocheRecipesPayload.CODEC);
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
            if (ServerPlayNetworking.canSend(player, net.industrialnexus.steelworks.network.ClocheRecipesPayload.TYPE)) {
                ServerPlayNetworking.send(player, new net.industrialnexus.steelworks.network.ClocheRecipesPayload(
                        SWRecipes.CLOCHE.loaded(), SWRecipes.FERTILIZER.loaded()));
            }
        });
        PayloadTypeRegistry.clientboundPlay().register(net.industrialnexus.steelworks.network.MineralsPayload.TYPE,
                net.industrialnexus.steelworks.network.MineralsPayload.CODEC);
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
            if (ServerPlayNetworking.canSend(player, net.industrialnexus.steelworks.network.MineralsPayload.TYPE)) {
                ServerPlayNetworking.send(player, new net.industrialnexus.steelworks.network.MineralsPayload(SWRecipes.MINERAL.loaded()));
            }
        });
        // observador ressonante: a lista da tela e os tíquetes de chunk, um tipo próprio
        PayloadTypeRegistry.clientboundPlay().register(net.industrialnexus.steelworks.network.ResonanzNearbyPayload.TYPE,
                net.industrialnexus.steelworks.network.ResonanzNearbyPayload.CODEC);
        net.industrialnexus.steelworks.block.entity.ResonanzTickets.init();
        // as torres de rádio que a torre ouve, para o mapa da tela
        PayloadTypeRegistry.clientboundPlay().register(net.industrialnexus.steelworks.network.RadioTowerNearbyPayload.TYPE,
                net.industrialnexus.steelworks.network.RadioTowerNearbyPayload.CODEC);
        // fios de redstone: a rede que se refaz na batida seguinte e os botões da tela da chave de fenda
        net.industrialnexus.steelworks.wire.RedstoneWires.init();
        PayloadTypeRegistry.serverboundPlay().register(net.industrialnexus.steelworks.network.RedstoneConfigPayload.TYPE,
                net.industrialnexus.steelworks.network.RedstoneConfigPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(net.industrialnexus.steelworks.network.RedstoneConfigPayload.TYPE,
                (payload, context) -> payload.apply(context.player()));
        // fatia 7ab: o nome escrito na tela do caixote, e a receita do IE que gira e copia (o caixote reforçado)
        PayloadTypeRegistry.serverboundPlay().register(net.industrialnexus.steelworks.network.CrateNamePayload.TYPE,
                net.industrialnexus.steelworks.network.CrateNamePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(net.industrialnexus.steelworks.network.CrateNamePayload.TYPE,
                (payload, context) -> payload.apply(context.player()));
        net.industrialnexus.steelworks.recipe.TurnAndCopyRecipe.register();
        net.industrialnexus.steelworks.recipe.RevolverAssemblyRecipe.register();
        net.industrialnexus.steelworks.recipe.PotionBulletFillRecipe.register();
        net.industrialnexus.steelworks.recipe.SpeedloaderLoadRecipe.register();
        net.industrialnexus.steelworks.recipe.PowerpackAttachRecipe.register();
        // fatia 8m: o fluido como ingrediente, o galão que enche pela bancada e o protetor de ouvido no capacete
        net.industrialnexus.steelworks.recipe.FluidStackIngredient.register();
        net.industrialnexus.steelworks.recipe.JerrycanRefillRecipe.register();
        net.industrialnexus.steelworks.recipe.EarmuffsAttachRecipe.register();
        net.industrialnexus.steelworks.item.JerrycanItem.registerStorage(SWItems.JERRYCAN.get());
        PayloadTypeRegistry.serverboundPlay().register(net.industrialnexus.steelworks.network.ToolConfigPayload.TYPE,
                net.industrialnexus.steelworks.network.ToolConfigPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(net.industrialnexus.steelworks.network.ToolConfigPayload.TYPE,
                (payload, context) -> payload.apply(context.player()));
        net.industrialnexus.steelworks.block.CrateBlock.registerHammer();
        net.industrialnexus.steelworks.block.TurntableBlock.registerHammer();
        net.industrialnexus.steelworks.block.ItemBatcherBlock.registerHammer();
        // calhas: o que canos e funis põem vira item caindo nela; o martelo gira, e agachado faz canto
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> net.industrialnexus.steelworks.block.ChuteBlock.insertion(level, pos),
                SWBlocks.CHUTES.values().stream().map(RegistryObject::get).toArray(net.minecraft.world.level.block.Block[]::new));
        net.industrialnexus.steelworks.block.ChuteBlock.registerHammer();
        net.industrialnexus.steelworks.block.BalloonBlock.registerHammer();
        // válvula de cano: entra por trás e sai pela frente; com sinal, fecha
        FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> net.industrialnexus.steelworks.block.PipeValveBlock.storage(level, pos, state, side),
                SWBlocks.PIPE_VALVE.get());
        // cortina de tiras: a chave de fenda liga o sinal forte
        net.industrialnexus.steelworks.block.StripCurtainBlock.registerScrewdriver();
        net.industrialnexus.steelworks.block.ElectromagnetBlock.registerScrewdriver();
        net.industrialnexus.steelworks.block.entity.ElectromagnetBlockEntity.registerAttachments();
        net.industrialnexus.steelworks.world.SpawnInterdiction.register();
        net.industrialnexus.steelworks.block.FloodlightBlock.registerTools();
        net.industrialnexus.steelworks.block.RazorWireBlock.registerHammer();
        net.industrialnexus.steelworks.block.TeslaCoilBlock.registerScrewdriver();
        net.industrialnexus.steelworks.block.TurretBlock.registerScrewdriver();
        // fatia 8c: o tanque da furadeira (só combustível de furadeira, o tamanho com a melhoria) e o barulho dela
        FluidStorage.ITEM.registerForItems((stack, context) -> new net.industrialnexus.machines.item.ItemFluidStorage(context,
                        net.industrialnexus.steelworks.item.MiningDrillItem.capacity(stack) * net.industrialnexus.steelworks.item.MiningDrillItem.MB,
                        net.industrialnexus.steelworks.item.MiningDrillItem::isFuel),
                SWItems.MINING_DRILL.get());
        net.industrialnexus.steelworks.item.tool.NoisyToolNetwork.register();
        // fatia 8e: o tanque da serra circular, a derrubada de árvores e a rodinha que troca a lâmina
        FluidStorage.ITEM.registerForItems((stack, context) -> new net.industrialnexus.machines.item.ItemFluidStorage(context,
                        net.industrialnexus.steelworks.item.BuzzsawItem.capacity(stack) * net.industrialnexus.steelworks.item.MiningDrillItem.MB,
                        net.industrialnexus.steelworks.item.MiningDrillItem::isFuel),
                SWItems.BUZZSAW.get());
        net.industrialnexus.steelworks.item.BuzzsawItem.register();
        // fatia 8i: o tanque do lança-químicos (qualquer fluido), a gota sincronizada, o que cada fluido faz e o que os
        // fluidos fazem com quem entra neles
        FluidStorage.ITEM.registerForItems((stack, context) -> new net.industrialnexus.machines.item.ItemFluidStorage(context,
                        (long) net.industrialnexus.steelworks.item.ChemthrowerItem.capacity(stack) * net.industrialnexus.steelworks.item.MiningDrillItem.MB,
                        variant -> true),
                SWItems.CHEMTHROWER.get());
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityDataRegistry.register(Steelworks.id("fluid_variant"),
                net.industrialnexus.steelworks.entity.ChemthrowerShot.FLUID_SERIALIZER);
        net.industrialnexus.steelworks.item.chemthrower.ChemthrowerEffects.init();
        net.industrialnexus.steelworks.fluid.FluidEffects.init();
        // fatia 8j: o gancho — a sincronização com quem vai pendurado e a distância percorrida
        PayloadTypeRegistry.clientboundPlay().register(net.industrialnexus.steelworks.network.SkyhookSyncPayload.TYPE,
                net.industrialnexus.steelworks.network.SkyhookSyncPayload.CODEC);
        net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.CUSTOM_STAT,
                net.industrialnexus.steelworks.entity.SkylineHook.SKYHOOK_DISTANCE, net.industrialnexus.steelworks.entity.SkylineHook.SKYHOOK_DISTANCE);
        net.minecraft.stats.Stats.CUSTOM.get(net.industrialnexus.steelworks.entity.SkylineHook.SKYHOOK_DISTANCE,
                net.minecraft.stats.StatFormatter.DISTANCE);
        PayloadTypeRegistry.serverboundPlay().register(net.industrialnexus.steelworks.network.ScrollwheelPayload.TYPE,
                net.industrialnexus.steelworks.network.ScrollwheelPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(net.industrialnexus.steelworks.network.ScrollwheelPayload.TYPE,
                (payload, context) -> payload.apply(context.player()));
        // fatia 8k: a luva magnética do escudo
        PayloadTypeRegistry.serverboundPlay().register(net.industrialnexus.steelworks.network.MagnetEquipPayload.TYPE,
                net.industrialnexus.steelworks.network.MagnetEquipPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(net.industrialnexus.steelworks.network.MagnetEquipPayload.TYPE,
                (payload, context) -> payload.apply(context.player()));
        // fatia 8l: a antena da mochila presa a um fio, avisada a todos
        PayloadTypeRegistry.clientboundPlay().register(net.industrialnexus.steelworks.network.PowerpackAntennaPayload.TYPE,
                net.industrialnexus.steelworks.network.PowerpackAntennaPayload.CODEC);
        // fatia 7ac: o disfarce de caixote, avisado a todos os clientes, e o roubo do caixote
        PayloadTypeRegistry.clientboundPlay().register(net.industrialnexus.steelworks.network.IncognitoSyncPayload.TYPE,
                net.industrialnexus.steelworks.network.IncognitoSyncPayload.CODEC);
        net.industrialnexus.steelworks.logic.CrateDisguise.register();
        // a instrução escolhida na tela da bancada de circuitos
        PayloadTypeRegistry.serverboundPlay().register(net.industrialnexus.steelworks.network.CircuitTablePayload.TYPE,
                net.industrialnexus.steelworks.network.CircuitTablePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(net.industrialnexus.steelworks.network.CircuitTablePayload.TYPE,
                (payload, context) -> payload.apply(context.player()));
        // veios minerais: o salvamento de cada dimensão e a geração em todo bioma ({@code neoforge:any} no IE)
        FEATURES.register();
        net.industrialnexus.steelworks.mineral.Minerals.register();
        net.industrialnexus.steelworks.command.MineralCommand.register();
        // fatia 8q: as profissões do IE, as trocas delas e as casas nas aldeias
        net.industrialnexus.steelworks.village.SWVillagers.register();
        BiomeModifications.addFeature(BiomeSelectors.all(), GenerationStep.Decoration.UNDERGROUND_ORES,
                ResourceKey.create(Registries.PLACED_FEATURE, id("mineral_veins")));

        // fios entre conectores: o salvamento, o envio aos jogadores e as ligações na rede do Craft Energy
        Wires.register();

        // canos chegam ao mestre da coqueria por qualquer casa; no IE o alto-forno bruto e o forno de liga não têm
        // acesso nenhum (a automação é do alto-forno aprimorado)
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlockEntity master = ((StoneMultiblockBlock) state.getBlock()).master(level, pos, state);
            return master != null ? master.itemStorage() : null;
        }, SWBlocks.COKE_OVEN.get());
        // o aprimorado só tem as três bocas do IE: entrada por cima do funil, aço por trás e escória pela frente
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            return block.master(level, pos, state) instanceof ImprovedBlastFurnaceBlockEntity furnace ? furnace.storageAt(block.local(state), side) : null;
        }, SWBlocks.IMPROVED_BLAST_FURNACE.get());
        // britador: canos só nas casas do funil (entrada direta na fila); energia só por cima da casa (4, 1, 1)
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (!CrusherBlockEntity.isInput(block.local(state), false)) return null;
            return block.master(level, pos, state) instanceof CrusherBlockEntity crusher ? crusher.insertion() : null;
        }, SWBlocks.CRUSHER.get());
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (side != Direction.UP || !block.local(state).equals(CrusherBlockEntity.ENERGY)) return null;
            return block.master(level, pos, state) instanceof CrusherBlockEntity crusher ? crusher.energy() : null;
        }, SWBlocks.CRUSHER.get());
        // tanque de chapa: entra e sai pelo meio de baixo, só entra pelo meio de cima ({@code SheetmetalTankLogic})
        FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            BlockPos local = block.local(state);
            if (!local.equals(SheetmetalTankBlockEntity.IO) && !local.equals(SheetmetalTankBlockEntity.INPUT)) return null;
            if (!(block.master(level, pos, state) instanceof SheetmetalTankBlockEntity tank)) return null;
            return local.equals(SheetmetalTankBlockEntity.IO) ? tank.tank() : tank.input();
        }, SWBlocks.SHEETMETAL_TANK.get());
        // prancheta automática: canos e energia (por cima) só na engenharia leve da frente
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (!block.local(state).equals(net.industrialnexus.steelworks.block.entity.AutomatedWorkbenchBlockEntity.INPUT)) return null;
            return block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.AutomatedWorkbenchBlockEntity bench ? bench.insertion() : null;
        }, SWBlocks.AUTOMATED_WORKBENCH.get());
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (side != Direction.UP || !block.local(state).equals(net.industrialnexus.steelworks.block.entity.AutomatedWorkbenchBlockEntity.ENERGY)) return null;
            return block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.AutomatedWorkbenchBlockEntity bench ? bench.energy() : null;
        }, SWBlocks.AUTOMATED_WORKBENCH.get());
        // espremedora e fermentador: canos põem na cuba de trás e tiram pela direita da cuba do meio; o fluido sai pela
        // direita do cano de baixo; a energia entra por cima da engenharia leve da frente ({@code SqueezerLogic} e
        // {@code FermenterLogic.registerCapabilities})
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            BlockPos local = block.local(state);
            if (!(block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.FluidProcessBlockEntity squeezer)) return null;
            if (local.equals(net.industrialnexus.steelworks.block.entity.FluidProcessBlockEntity.ITEM_INPUT)) return squeezer.insertion();
            if (local.equals(net.industrialnexus.steelworks.block.entity.FluidProcessBlockEntity.ITEM_OUTPUT)
                    && side == squeezer.facing().getCounterClockWise()) return squeezer.extraction();
            return null;
        }, SWBlocks.SQUEEZER.get(), SWBlocks.FERMENTER.get());
        FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (!block.local(state).equals(net.industrialnexus.steelworks.block.entity.FluidProcessBlockEntity.FLUID_OUTPUT)) return null;
            if (!(block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.FluidProcessBlockEntity squeezer)) return null;
            return side == squeezer.facing().getCounterClockWise() ? squeezer.fluidOutput() : null;
        }, SWBlocks.SQUEEZER.get(), SWBlocks.FERMENTER.get());
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (side != Direction.UP || !block.local(state).equals(net.industrialnexus.steelworks.block.entity.FluidProcessBlockEntity.ENERGY)) return null;
            return block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.FluidProcessBlockEntity squeezer ? squeezer.energy() : null;
        }, SWBlocks.SQUEEZER.get(), SWBlocks.FERMENTER.get());
        // refinaria: os canos das pontas põem nos tanques de entrada pelo lado de fora; a saída é a face da frente da
        // engenharia pesada de baixo; a energia entra por cima da engenharia leve de trás ({@code RefineryLogic})
        FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (!(block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.RefineryBlockEntity refinery)) return null;
            BlockPos local = block.local(state);
            Direction facing = refinery.facing();
            if (local.equals(net.industrialnexus.steelworks.block.entity.RefineryBlockEntity.LEFT_INPUT) && side == facing.getClockWise()
                    || local.equals(net.industrialnexus.steelworks.block.entity.RefineryBlockEntity.RIGHT_INPUT) && side == facing.getCounterClockWise()) {
                return refinery.fluidInput();
            }
            if (local.equals(net.industrialnexus.steelworks.block.entity.RefineryBlockEntity.OUTPUT) && side == facing) return refinery.fluidOutput();
            return null;
        }, SWBlocks.REFINERY.get());
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (side != Direction.UP || !block.local(state).equals(net.industrialnexus.steelworks.block.entity.RefineryBlockEntity.ENERGY)) return null;
            return block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.RefineryBlockEntity refinery ? refinery.energy() : null;
        }, SWBlocks.REFINERY.get());
        // gerador a diesel: combustível pelos canos das pontas de trás, de fora; a energia sai por cima dos três geradores
        // de cima ({@code DieselGeneratorLogic})
        FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (!(block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.DieselGeneratorBlockEntity generator)) return null;
            BlockPos local = block.local(state);
            Direction facing = generator.facing();
            if (local.equals(net.industrialnexus.steelworks.block.entity.DieselGeneratorBlockEntity.LEFT_INPUT) && side == facing.getClockWise()
                    || local.equals(net.industrialnexus.steelworks.block.entity.DieselGeneratorBlockEntity.RIGHT_INPUT) && side == facing.getCounterClockWise()) {
                return generator.fluidInput();
            }
            return null;
        }, SWBlocks.DIESEL_GENERATOR.get());
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            BlockPos local = block.local(state);
            if (side != Direction.UP || local.getY() != net.industrialnexus.steelworks.block.entity.DieselGeneratorBlockEntity.OUTPUT_Y
                    || local.getZ() != net.industrialnexus.steelworks.block.entity.DieselGeneratorBlockEntity.OUTPUT_Z) return null;
            return block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.DieselGeneratorBlockEntity generator ? generator.energy() : null;
        }, SWBlocks.DIESEL_GENERATOR.get());
        // misturador: fluido entra pelo cano da esquerda, de fora, e sai pela face da frente do cano da frente; itens pelas
        // chapas de trás; energia por cima da engenharia leve da frente ({@code MixerLogic})
        FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (!(block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.MixerBlockEntity mixer)) return null;
            BlockPos local = block.local(state);
            Direction facing = mixer.facing();
            if (local.equals(net.industrialnexus.steelworks.block.entity.MixerBlockEntity.FLUID_INPUT) && side == facing.getClockWise()) return mixer.fluidInput();
            if (local.equals(net.industrialnexus.steelworks.block.entity.MixerBlockEntity.FLUID_OUTPUT) && side == facing) return mixer.fluidOutput();
            return null;
        }, SWBlocks.MIXER.get());
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (!block.local(state).equals(net.industrialnexus.steelworks.block.entity.MixerBlockEntity.ITEM_INPUT)) return null;
            return block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.MixerBlockEntity mixer ? mixer.items() : null;
        }, SWBlocks.MIXER.get());
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (side != Direction.UP || !block.local(state).equals(net.industrialnexus.steelworks.block.entity.MixerBlockEntity.ENERGY)) return null;
            return block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.MixerBlockEntity mixer ? mixer.energy() : null;
        }, SWBlocks.MIXER.get());
        // envasadora: fluido só entra pelas faces de fora da chapa de trás embaixo (a de trás e a da direita); itens pela
        // direita da esteira de entrada; energia por cima da engenharia leve de trás ({@code BottlingMachineLogic})
        FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (!block.local(state).equals(net.industrialnexus.steelworks.block.entity.BottlingMachineBlockEntity.FLUID_INPUT)
                    || !(block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.BottlingMachineBlockEntity bottling)) return null;
            Direction facing = bottling.facing();
            return side == null || side == facing.getOpposite() || side == facing.getClockWise() ? bottling.fluidInput() : null;
        }, SWBlocks.BOTTLING_MACHINE.get());
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (!block.local(state).equals(net.industrialnexus.steelworks.block.entity.BottlingMachineBlockEntity.INPUT)
                    || !(block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.BottlingMachineBlockEntity bottling)) return null;
            return side == null || side == bottling.facing().getClockWise() ? bottling.insertion() : null;
        }, SWBlocks.BOTTLING_MACHINE.get());
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (side != Direction.UP || !block.local(state).equals(net.industrialnexus.steelworks.block.entity.BottlingMachineBlockEntity.ENERGY)) return null;
            return block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.BottlingMachineBlockEntity bottling ? bottling.energy() : null;
        }, SWBlocks.BOTTLING_MACHINE.get());
        // forno a arco: entradas pelo tijolo de cima da esquerda e aditivos pelo da direita (qualquer lado); as saídas
        // pela frente do caldeirão e a escória pelas costas da chapa do meio; energia pelas costas das três de trás
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (!(block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity furnace)) return null;
            BlockPos local = block.local(state);
            if (local.equals(net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity.INPUT)) return furnace.insertion();
            if (local.equals(net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity.ADDITIVES)) return furnace.additiveStorage();
            if (local.equals(net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity.OUTPUT) && side == furnace.facing()) return furnace.outputStorage();
            if (local.equals(net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity.SLAG) && side == furnace.facing().getOpposite()) return furnace.slagStorage();
            return null;
        }, SWBlocks.ARC_FURNACE.get());
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (!net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity.ENERGY.contains(block.local(state))) return null;
            if (!(block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity furnace)) return null;
            return side == furnace.facing().getOpposite() ? furnace.energy() : null;
        }, SWBlocks.ARC_FURNACE.get());
        // montadora: itens pela face de fora da esteira da frente, fluido pela do andaime debaixo dela e energia por cima
        // do teto ({@code AssemblerLogic})
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (!block.local(state).equals(net.industrialnexus.steelworks.block.entity.AssemblerBlockEntity.ITEM_INPUT)
                    || !(block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.AssemblerBlockEntity assembler)) return null;
            return side == null || side == assembler.facing() ? assembler.insertion() : null;
        }, SWBlocks.ASSEMBLER.get());
        FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (!block.local(state).equals(net.industrialnexus.steelworks.block.entity.AssemblerBlockEntity.FLUID_INPUT)
                    || !(block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.AssemblerBlockEntity assembler)) return null;
            return side == null || side == assembler.facing() ? assembler.fluidInput() : null;
        }, SWBlocks.ASSEMBLER.get());
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (side != Direction.UP || !block.local(state).equals(net.industrialnexus.steelworks.block.entity.AssemblerBlockEntity.ENERGY)) return null;
            return block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.AssemblerBlockEntity assembler ? assembler.energy() : null;
        }, SWBlocks.ASSEMBLER.get());
        // escavadeira: energia pelas três tomadas do lado do motor ({@code ExcavatorLogic}, {@code RelativeBlockFace.LEFT})
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (!net.industrialnexus.steelworks.block.entity.ExcavatorBlockEntity.ENERGY.contains(block.local(state))
                    || !(block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.ExcavatorBlockEntity excavator)) return null;
            return side == null || side == excavator.facing().getCounterClockWise() ? excavator.energy() : null;
        }, SWBlocks.EXCAVATOR.get());
        // observador ressonante: energia pela face de fora da engenharia leve de um lado e papel pela do outro
        // ({@code ChunkLoaderLogic}: LEFT e RIGHT)
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (!block.local(state).equals(net.industrialnexus.steelworks.block.entity.ResonanzObserverBlockEntity.ENERGY)
                    || !(block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.ResonanzObserverBlockEntity observer)) return null;
            return side == null || side == observer.facing().getCounterClockWise() ? observer.energy() : null;
        }, SWBlocks.RESONANZ_OBSERVER.get());
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (!block.local(state).equals(net.industrialnexus.steelworks.block.entity.ResonanzObserverBlockEntity.PAPER_INPUT)
                    || !(block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.ResonanzObserverBlockEntity observer)) return null;
            return side == null || side == observer.facing().getClockWise() ? observer.paperInput() : null;
        }, SWBlocks.RESONANZ_OBSERVER.get());
        // estante de caixotes: canos por uma fileira de caixotes, conforme a face ({@code ShelfLogic.State.getItemHandler})
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            return side != null && block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.ShelfBlockEntity shelf
                    ? shelf.storage(block.local(state), side) : null;
        }, SWBlocks.SHELF.get());
        // torre de rádio: energia pela face de cima da engenharia leve da frente ({@code RadioTowerLogic.ENERGY_INPUT})
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (!block.local(state).equals(net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity.ENERGY)
                    || !(block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity tower)) return null;
            return side == null || side == net.minecraft.core.Direction.UP ? tower.energy() : null;
        }, SWBlocks.RADIO_TOWER.get());
        // para-raios: a energia sai pelos meios dos lados da camada do meio ({@code LightningRodLogic})
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            BlockPos local = block.local(state);
            if (side == null || !side.getAxis().isHorizontal() || local.getY() != 1 || (local.getX() + local.getZ()) % 2 != 1) return null;
            return block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.LightningRodBlockEntity rod ? rod.energy() : null;
        }, SWBlocks.LIGHTNING_ROD.get());
        // serraria: canos e esteiras só na casa de entrada; energia só por cima da engenharia leve do meio de trás
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (!block.local(state).equals(net.industrialnexus.steelworks.block.entity.SawmillBlockEntity.INPUT)) return null;
            return block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.SawmillBlockEntity saw ? saw.insertion() : null;
        }, SWBlocks.SAWMILL.get());
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (side != Direction.UP || !block.local(state).equals(net.industrialnexus.steelworks.block.entity.SawmillBlockEntity.ENERGY)) return null;
            return block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.SawmillBlockEntity saw ? saw.energy() : null;
        }, SWBlocks.SAWMILL.get());
        // prensa de metal: canos e esteiras só na casa de entrada; energia só por cima da engenharia pesada
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (!block.local(state).equals(net.industrialnexus.steelworks.block.entity.MetalPressBlockEntity.INPUT)) return null;
            return block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.MetalPressBlockEntity press ? press.insertion() : null;
        }, SWBlocks.METAL_PRESS.get());
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            if (side != Direction.UP || !block.local(state).equals(net.industrialnexus.steelworks.block.entity.MetalPressBlockEntity.ENERGY)) return null;
            return block.master(level, pos, state) instanceof net.industrialnexus.steelworks.block.entity.MetalPressBlockEntity press ? press.energy() : null;
        }, SWBlocks.METAL_PRESS.get());
        // silo: põe e tira pelo meio de baixo e pelo meio de cima ({@code SiloLogic})
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            StoneMultiblockBlock block = (StoneMultiblockBlock) state.getBlock();
            BlockPos local = block.local(state);
            if (!local.equals(SiloBlockEntity.IO) && !local.equals(SiloBlockEntity.TOP)) return null;
            return block.master(level, pos, state) instanceof SiloBlockEntity silo ? silo.storage() : null;
        }, SWBlocks.SILO.get());
        // os 18 espaços de guardar da bancada do engenheiro abrem para os canos por qualquer lado
        ItemStorage.SIDED.registerForBlockEntity((table, side) -> ContainerStorage.of(table.storage(), side), SWBlockEntities.ENGINEERS_CRAFTING_TABLE.get());
        // capacitores: cada face mostra a entrada, a saída ou nada, conforme a configuração dela
        CraftEnergyApi.NODE.registerForBlockEntity(CapacitorBlockEntity::node, SWBlockEntities.CAPACITOR.get());
        CapacitorBlock.registerHammer();
        // barris: cima e baixo conforme a configuração; pelos lados não passa nada
        FluidStorage.SIDED.registerForBlockEntity(net.industrialnexus.steelworks.block.entity.BarrelBlockEntity::storage, SWBlockEntities.BARREL.get());
        ItemStorage.SIDED.registerForBlockEntity((sorter, side) -> side == null ? null : sorter.storage(side), SWBlockEntities.SORTER.get());
        FluidStorage.SIDED.registerForBlockEntity((sorter, side) -> side == null ? null : sorter.storage(side), SWBlockEntities.FLUID_SORTER.get());
        ItemStorage.SIDED.registerForBlockEntity(net.industrialnexus.steelworks.block.entity.ItemBatcherBlockEntity::storage, SWBlockEntities.ITEM_BATCHER.get());
        net.industrialnexus.steelworks.block.BarrelBlock.registerHammer();
        // cano de fluido: cada lado ligado aceita e reparte pela rede; desligado, não se vê
        FluidStorage.SIDED.registerForBlockEntity(net.industrialnexus.steelworks.block.entity.FluidPipeBlockEntity::storage, SWBlockEntities.FLUID_PIPE.get());
        // bomba de pressão: fluido por qualquer face da bomba (entra pela de entrada, sai pela de saída); energia só por
        // cima da coluna
        FluidStorage.SIDED.registerForBlockEntity((pump, side) -> side == null ? null : pump.storage(side), SWBlockEntities.FLUID_PUMP.get());
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            if (side != Direction.UP || !state.getValue(net.industrialnexus.steelworks.block.FluidPumpBlock.DUMMY)) return null;
            var pump = net.industrialnexus.steelworks.block.FluidPumpBlock.master(level, pos, state);
            return pump == null ? null : pump.energy();
        }, SWBlocks.PRESSURE_PUMP.get());
        net.industrialnexus.steelworks.block.FluidPumpBlock.registerTools();
        // saída de fluido: entra pelas faces de entrada
        FluidStorage.SIDED.registerForBlockEntity(net.industrialnexus.steelworks.block.entity.FluidPlacerBlockEntity::storage, SWBlockEntities.FLUID_PLACER.get());
        net.industrialnexus.steelworks.block.FluidPlacerBlock.registerTools();
        net.industrialnexus.steelworks.block.FluidPipeBlock.registerHammer();
        // esteiras: o que canos e funis põem vira item em cima; o martelo gira, e com shift faz rampa ou muda o painel
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.insertion(level, pos),
                SWBlocks.CONVEYOR_BASIC.get(), SWBlocks.CONVEYOR_REDSTONE.get(), SWBlocks.CONVEYOR_DROPPER.get(),
                SWBlocks.CONVEYOR_VERTICAL.get(), SWBlocks.CONVEYOR_SPLITTER.get(), SWBlocks.CONVEYOR_EXTRACT.get());
        net.industrialnexus.steelworks.block.conveyor.ConveyorTools.register();
        net.industrialnexus.steelworks.block.conveyor.ExtractConveyorBlock.registerScrewdriver();
        net.industrialnexus.steelworks.block.deco.DecoTools.register();
        // dínamo: a energia sai por todas as faces menos a da frente, por onde entra a rotação
        CraftEnergyApi.NODE.registerForBlockEntity(DynamoBlockEntity::node, SWBlockEntities.DYNAMO.get());
        // termoelétrico: sai por todas as faces; aquecedor de fornalha: entra só pela tomada
        CraftEnergyApi.NODE.registerForBlockEntity(ThermoelectricBlockEntity::node, SWBlockEntities.THERMOELECTRIC.get());
        CraftEnergyApi.NODE.registerForBlockEntity(FurnaceHeaterBlockEntity::node, SWBlockEntities.FURNACE_HEATER.get());
        // estação de carga: energia por baixo ou por trás; o item entra e sai por qualquer lado
        CraftEnergyApi.NODE.registerForBlockEntity(net.industrialnexus.steelworks.block.entity.ChargingStationBlockEntity::node, SWBlockEntities.CHARGING_STATION.get());
        ItemStorage.SIDED.registerForBlockEntity((station, side) -> net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage.of(station.inventory(), side),
                SWBlockEntities.CHARGING_STATION.get());
        // bobina de Tesla: a energia entra pela base, por qualquer lado; os raios vão para quem vê o pedaço
        CraftEnergyApi.NODE.registerForBlockEntity((coil, side) -> coil.energy(), SWBlockEntities.TESLA_COIL.get());
        // fatia 8o: a torreta de balas — energia pela base, por qualquer lado; a lista de nomes e os botões da tela
        CraftEnergyApi.NODE.registerForBlockEntity((turret, side) -> turret.energy(), SWBlockEntities.TURRET_GUN.get());
        // fatia 8p: a lança-químicos — energia igual; o fluido entra por baixo e por trás da base
        CraftEnergyApi.NODE.registerForBlockEntity((turret, side) -> turret.energy(), SWBlockEntities.TURRET_CHEM.get());
        FluidStorage.SIDED.registerForBlockEntity(net.industrialnexus.steelworks.block.entity.TurretChemBlockEntity::storage, SWBlockEntities.TURRET_CHEM.get());
        PayloadTypeRegistry.clientboundPlay().register(net.industrialnexus.steelworks.network.TurretTargetsPayload.TYPE,
                net.industrialnexus.steelworks.network.TurretTargetsPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(net.industrialnexus.steelworks.network.TurretConfigPayload.TYPE,
                net.industrialnexus.steelworks.network.TurretConfigPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(net.industrialnexus.steelworks.network.TurretConfigPayload.TYPE,
                (payload, context) -> payload.apply(context.player()));
        PayloadTypeRegistry.clientboundPlay().register(net.industrialnexus.steelworks.network.TeslaZapPayload.TYPE,
                net.industrialnexus.steelworks.network.TeslaZapPayload.CODEC);
        // eletroímã: energia por todos os lados menos a frente
        CraftEnergyApi.NODE.registerForBlockEntity(net.industrialnexus.steelworks.block.entity.ElectromagnetBlockEntity::node, SWBlockEntities.ELECTROMAGNET.get());
        // a energia do pré-aquecedor entra só por cima do bloco de cima
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            if (side != Direction.UP || state.getValue(PreheaterBlock.PART) != 2) return null;
            return level.getBlockEntity(pos.below(2)) instanceof PreheaterBlockEntity heater ? heater.energy() : null;
        }, SWBlocks.BLAST_FURNACE_PREHEATER.get());
        FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) ->
                ((StoneMultiblockBlock) state.getBlock()).master(level, pos, state) instanceof CokeOvenBlockEntity oven ? oven.fluidStorage() : null,
                SWBlocks.COKE_OVEN.get());
        // sonda de testemunho: energia pelos lados da parte de baixo
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            if (side != null && (state.getValue(net.industrialnexus.steelworks.block.SampleDrillBlock.PART) != 0 || !side.getAxis().isHorizontal())) return null;
            var drill = net.industrialnexus.steelworks.block.SampleDrillBlock.master(level, pos, state);
            return drill == null ? null : drill.energy();
        }, SWBlocks.SAMPLE_DRILL.get());
        // bancada de circuitos ({@code CircuitTableBlockEntity.registerCapabilities}): a tomada fica atrás da outra metade
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            if (side != null && !(state.getValue(net.industrialnexus.steelworks.block.WorkbenchBlock.DUMMY)
                    && side == state.getValue(net.industrialnexus.steelworks.block.WorkbenchBlock.FACING))) return null;
            BlockPos master = net.industrialnexus.steelworks.block.WorkbenchBlock.masterPos(pos, state);
            return level.getBlockEntity(master) instanceof net.industrialnexus.steelworks.block.entity.CircuitTableBlockEntity table ? table.energy() : null;
        }, SWBlocks.CIRCUIT_TABLE.get());
        // redoma de cultivo ({@code ClocheBlockEntity.registerCapabilities}): energia pelos lados da parte de baixo no
        // eixo de través e por cima da de cima; fertilizante e tanque pela frente, por trás, por cima e por baixo da de
        // baixo; a colheita sai pela portinhola da do meio, no lado oposto ao FACING (a frente, virada para quem pôs)
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            int part = state.getValue(net.industrialnexus.steelworks.block.GardenClocheBlock.PART);
            Direction across = state.getValue(net.industrialnexus.steelworks.block.GardenClocheBlock.FACING).getClockWise();
            if (side != null && !(part == 0 && side.getAxis() == across.getAxis()) && !(part == 2 && side == Direction.UP)) return null;
            var cloche = net.industrialnexus.steelworks.block.GardenClocheBlock.master(level, pos, state);
            return cloche == null ? null : cloche.energy();
        }, SWBlocks.GARDEN_CLOCHE.get());
        ItemStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            int part = state.getValue(net.industrialnexus.steelworks.block.GardenClocheBlock.PART);
            Direction facing = state.getValue(net.industrialnexus.steelworks.block.GardenClocheBlock.FACING);
            var cloche = net.industrialnexus.steelworks.block.GardenClocheBlock.master(level, pos, state);
            if (cloche == null) return null;
            if (side == null || (part == 0 && side.getAxis() != facing.getClockWise().getAxis())) return cloche.fertilizerInput();
            return part == 1 && side == facing.getOpposite() ? cloche.outputs() : null;
        }, SWBlocks.GARDEN_CLOCHE.get());
        FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> {
            int part = state.getValue(net.industrialnexus.steelworks.block.GardenClocheBlock.PART);
            Direction across = state.getValue(net.industrialnexus.steelworks.block.GardenClocheBlock.FACING).getClockWise();
            if (side != null && !(part == 0 && side.getAxis() != across.getAxis())) return null;
            var cloche = net.industrialnexus.steelworks.block.GardenClocheBlock.master(level, pos, state);
            return cloche == null ? null : cloche.tank();
        }, SWBlocks.GARDEN_CLOCHE.get());

        for (String vein : ORE_VEINS) {
            BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_ORES,
                    ResourceKey.create(Registries.PLACED_FEATURE, id("steelworks/" + vein)));
        }

        List<ResourceKey<LootTable>> grass = List.of(
                ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace("blocks/short_grass")),
                ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace("blocks/tall_grass")));
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            if (!source.isBuiltin() || !grass.contains(key)) return;
            LootPool pool = LootPool.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, registries), JsonParser.parseString(HEMP_FROM_GRASS))
                    .getOrThrow(error -> new IllegalStateException("Sementes de cânhamo na grama: " + error));
            table.pool(pool);
        });

        LOGGER.info("Steelworks carregado");
    }
}
