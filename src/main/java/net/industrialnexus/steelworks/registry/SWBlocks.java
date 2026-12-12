package net.industrialnexus.steelworks.registry;

import net.industrialnexus.steelworks.block.ConnectorBlock;
import net.industrialnexus.steelworks.wire.ConnectorKind;
import net.minecraft.world.level.material.PushReaction;
import java.util.EnumMap;
import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.HempBlock;
import net.industrialnexus.steelworks.block.CraftingTableBlock;
import net.industrialnexus.steelworks.block.PreheaterBlock;
import net.industrialnexus.steelworks.block.BreakerBlock;
import net.industrialnexus.steelworks.block.CapacitorBlock;
import net.industrialnexus.steelworks.block.DynamoBlock;
import net.industrialnexus.steelworks.block.deco.LampBlock;
import net.industrialnexus.steelworks.block.deco.MetalLadderBlock;
import net.industrialnexus.steelworks.block.deco.MetalScaffoldingBlock;
import net.industrialnexus.steelworks.block.deco.CushionBlock;
import net.industrialnexus.steelworks.block.deco.PostBlock;
import net.industrialnexus.steelworks.block.deco.WallmountBlock;
import net.industrialnexus.steelworks.block.deco.MetalScaffoldingSlabBlock;
import net.industrialnexus.steelworks.block.deco.SteelDoorBlock;
import net.industrialnexus.steelworks.block.deco.SteelTrapDoorBlock;
import net.industrialnexus.steelworks.block.deco.WarningSignBlock;
import net.industrialnexus.steelworks.block.deco.WindowBlock;
import net.industrialnexus.steelworks.block.FurnaceHeaterBlock;
import net.industrialnexus.steelworks.block.ThermoelectricBlock;
import net.industrialnexus.steelworks.block.WatermillBlock;
import net.industrialnexus.steelworks.block.WindmillBlock;
import net.industrialnexus.steelworks.block.TransformerBlock;
import net.industrialnexus.steelworks.block.WorkbenchBlock;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.ImprovedBlastFurnaceBlockEntity;
import net.industrialnexus.steelworks.block.entity.CrusherBlockEntity;
import net.industrialnexus.steelworks.multiblock.CrusherShapes;
import net.industrialnexus.steelworks.multiblock.ImprovedBlastFurnaceShapes;
import net.industrialnexus.steelworks.block.entity.AlloyKilnBlockEntity;
import net.industrialnexus.steelworks.block.entity.CokeOvenBlockEntity;
import net.industrialnexus.steelworks.block.entity.CrudeBlastFurnaceBlockEntity;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Blocos do Steelworks ({@code IEBlocks} do Immersive Engineering). Os que o Nexus já tinha — minério de chumbo e
 * de urânio, blocos de chumbo, prata, aço e urânio — não se repetem aqui.
 */
public final class SWBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, Steelworks.MODID);

    /** Metais de que o IE faz chapa, na ordem do {@code EnumMetals}. */
    public static final List<String> SHEETMETALS = List.of("copper", "aluminum", "lead", "silver", "nickel", "uranium",
            "constantan", "electrum", "steel", "iron", "gold");
    /** As 16 cores, na ordem do {@code DyeColor}. */
    public static final List<String> COLORS = List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink",
            "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");

    private static final List<RegistryObject<? extends Block>> ORDER = new ArrayList<>();
    /** Blocos sem item: a planta e as partes das estruturas formadas. */
    private static final Set<String> NO_ITEM = Set.of("hemp", "coke_oven", "crude_blast_furnace", "alloy_kiln", "improved_blast_furnace", "crusher",
            "sheetmetal_tank", "silo", "metal_press", "sawmill", "lightning_rod", "automated_workbench", "squeezer", "ethanol_fermenter", "refinery", "diesel_generator",
            "mixer", "bottling_machine", "arc_furnace", "assembler", "coresample", "excavator", "bucket_wheel", "resonanz_observer", "radio_tower", "crate", "reinforced_crate", "toolbox_block", "shelf", "feedthrough", "fake_light", "post_transformer", "potted_hemp",
            "treated_wood_wall_sign", "treated_wood_wall_hanging_sign", "steel_wall_sign", "steel_wall_hanging_sign", "aluminum_wall_sign",
            "aluminum_wall_hanging_sign");

    // ── minérios (o chumbo e o urânio são os do Industrial Core) ─────────────────────────────
    public static final RegistryObject<Block> ALUMINUM_ORE = ore("aluminum_ore");
    public static final RegistryObject<Block> DEEPSLATE_ALUMINUM_ORE = deepslateOre("deepslate_aluminum_ore");
    public static final RegistryObject<Block> SILVER_ORE = ore("silver_ore");
    public static final RegistryObject<Block> DEEPSLATE_SILVER_ORE = deepslateOre("deepslate_silver_ore");
    public static final RegistryObject<Block> NICKEL_ORE = ore("nickel_ore");
    public static final RegistryObject<Block> DEEPSLATE_NICKEL_ORE = deepslateOre("deepslate_nickel_ore");

    // ── blocos de minério bruto ────────────────────────────────────────────────────────────
    public static final RegistryObject<Block> RAW_ALUMINUM_BLOCK = rawBlock("raw_aluminum_block");
    public static final RegistryObject<Block> RAW_LEAD_BLOCK = rawBlock("raw_lead_block");
    public static final RegistryObject<Block> RAW_SILVER_BLOCK = rawBlock("raw_silver_block");
    public static final RegistryObject<Block> RAW_NICKEL_BLOCK = rawBlock("raw_nickel_block");
    public static final RegistryObject<Block> RAW_URANIUM_BLOCK = rawBlock("raw_uranium_block");

    // ── blocos de metal ────────────────────────────────────────────────────────────────────
    public static final RegistryObject<Block> ALUMINUM_BLOCK = storage("aluminum_block");
    public static final RegistryObject<Block> NICKEL_BLOCK = storage("nickel_block");
    public static final RegistryObject<Block> CONSTANTAN_BLOCK = storage("constantan_block");
    public static final RegistryObject<Block> ELECTRUM_BLOCK = storage("electrum_block");

    // ── chapas ─────────────────────────────────────────────────────────────────────────────
    public static final Map<String, RegistryObject<Block>> SHEETMETAL = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<SlabBlock>> SHEETMETAL_SLAB = new LinkedHashMap<>();
    /** Fatia 7bc: as lajes dos blocos de metal ({@code IEBlocks.registerSlab} dos {@code storage_*}), com as propriedades deles. */
    public static final Map<String, RegistryObject<SlabBlock>> STORAGE_SLAB = new LinkedHashMap<>();

    static {
        for (String metal : SHEETMETALS) sheetmetal("sheetmetal_" + metal);
        for (String color : COLORS) sheetmetal("sheetmetal_" + color);
        for (String metal : List.of("aluminum", "lead", "silver", "nickel", "uranium", "constantan", "electrum", "steel")) storageSlab(metal);
    }

    // ── madeira tratada ────────────────────────────────────────────────────────────────────
    public static final Map<String, RegistryObject<Block>> TREATED_WOOD = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<SlabBlock>> TREATED_WOOD_SLAB = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<StairBlock>> TREATED_WOOD_STAIRS = new LinkedHashMap<>();

    static {
        for (String style : List.of("horizontal", "vertical", "packaged")) {
            String name = "treated_wood_" + style;
            RegistryObject<Block> base = register(name, p -> new Block(p), SWBlocks::wood);
            TREATED_WOOD.put(style, base);
            TREATED_WOOD_SLAB.put(style, register(name + "_slab", SlabBlock::new, SWBlocks::wood));
            TREATED_WOOD_STAIRS.put(style, register(name + "_stairs",
                    p -> new StairBlock(base.get().defaultBlockState(), p) {}, SWBlocks::wood));
        }
    }

    public static final RegistryObject<FenceBlock> TREATED_FENCE = register("treated_fence", FenceBlock::new,
            SWBlocks::wood);
    /** Passarela de madeira tratada e a escada dela (fatia 7ad); não se tingem. */
    public static final RegistryObject<net.industrialnexus.steelworks.block.deco.CatwalkBlock> TREATED_CATWALK = register("treated_catwalk",
            p -> new net.industrialnexus.steelworks.block.deco.CatwalkBlock(false, p), SWBlocks::woodNoOcclusion);
    public static final RegistryObject<net.industrialnexus.steelworks.block.deco.CatwalkStairsBlock> TREATED_CATWALK_STAIRS = register("treated_catwalk_stairs",
            p -> new net.industrialnexus.steelworks.block.deco.CatwalkStairsBlock(false, p), SWBlocks::woodNoOcclusion);

    // ── pedra: coque e tijolos ─────────────────────────────────────────────────────────────
    public static final RegistryObject<Block> COKE_BLOCK = register("coke_block", Block::new,
            () -> stone(BlockSoundSets.STONE, MapColor.STONE).strength(5.0F, 6.0F));
    /** Concreto ({@code concrete} do IE): o que o concreto líquido do misturador vira ao endurecer. */
    public static final RegistryObject<Block> CONCRETE = register("concrete", Block::new,
            () -> stone(BlockSoundSets.STONE, MapColor.STONE).strength(2.0F, 10.0F));
    /** Bloco de duroplástico ({@code STONE_DECO_PROPS_NOT_SOLID}): translúcido, quebra fácil. */
    public static final RegistryObject<Block> DUROPLAST = register("duroplast", Block::new,
            () -> stone(BlockSoundSets.STONE, MapColor.STONE).strength(0.5F, 0.5F).noOcclusion());
    /** A laje que fica quando o concreto endurece numa lâmina fina. */
    public static final RegistryObject<SlabBlock> CONCRETE_SLAB = register("concrete_slab", SlabBlock::new,
            () -> stone(BlockSoundSets.STONE, MapColor.STONE).strength(2.0F, 10.0F));
    public static final RegistryObject<Block> COKE_BRICK = brick("coke_brick", MapColor.STONE, 2.0F, 8.0F, BlockSoundSets.NETHER_BRICKS);
    public static final RegistryObject<Block> BLAST_BRICK = brick("blast_brick", MapColor.COLOR_RED, 2.0F, 8.0F, BlockSoundSets.NETHER_BRICKS);
    public static final RegistryObject<Block> REINFORCED_BLAST_BRICK = brick("reinforced_blast_brick", MapColor.COLOR_RED, 2.5F, 12.0F, BlockSoundSets.NETHER_BRICKS);
    public static final RegistryObject<Block> KILN_BRICK = brick("kiln_brick", MapColor.STONE, 2.0F, 8.0F, BlockSoundSets.NETHER_BRICKS);
    public static final Map<String, RegistryObject<SlabBlock>> BRICK_SLAB = new LinkedHashMap<>();

    static {
        for (RegistryObject<Block> brick : List.of(COKE_BLOCK, COKE_BRICK, BLAST_BRICK, REINFORCED_BLAST_BRICK, KILN_BRICK)) {
            String name = brick.getId().getPath();
            BRICK_SLAB.put(name, register(name + "_slab", SlabBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(brick.get())));
        }
    }

    // ── cânhamo ────────────────────────────────────────────────────────────────────────────
    public static final RegistryObject<HempBlock> HEMP = register("hemp", HempBlock::new, () -> BlockBehaviour.Properties.of()
            .mapColor(MapColor.PLANT)
            .pushReaction(PushReaction.POPPED)
            .sound(BlockSoundSets.CROP)
            .noCollision()
            .instabreak()
            .randomTicks());

    // ── blocos de engenharia e vidro isolante ──────────────────────────────────────────────
    public static final RegistryObject<Block> LIGHT_ENGINEERING = register("light_engineering", Block::new, SWBlocks::metal);
    public static final RegistryObject<Block> HEAVY_ENGINEERING = register("heavy_engineering", Block::new, SWBlocks::metal);
    public static final RegistryObject<Block> RS_ENGINEERING = register("rs_engineering", Block::new, SWBlocks::metal);
    public static final RegistryObject<Block> BASIC_ENGINEERING = register("basic_engineering", Block::new, SWBlocks::wood);
    /** Vidro isolante ({@code STONE_DECO_PROPS_NOT_SOLID}): quebra rápido e não esconde as faces do vizinho. */
    public static final RegistryObject<Block> INSULATING_GLASS = register("insulating_glass", p -> new TransparentBlock(p) {}, SWBlocks::glass);
    public static final RegistryObject<SlabBlock> INSULATING_GLASS_SLAB = register("insulating_glass_slab", SlabBlock::new, SWBlocks::glass);

    // ── fatia 7ay: decoração de pedra (StoneDecoration do IE) ───────────────────────────────
    /** {@code STONE_DECO_PROPS}: concreto e concreto de cânhamo. */
    private static BlockBehaviour.Properties stoneDeco() {
        return stone(BlockSoundSets.STONE, MapColor.STONE).requiresCorrectToolForDrops().strength(2.0F, 10.0F);
    }

    /** {@code STONE_DECO_STONE_BRICK_PROPS}: os tijolos de concreto e de concreto de cânhamo. */
    private static BlockBehaviour.Properties stoneDecoBrick() {
        return stone(BlockSoundSets.STONE, MapColor.STONE).requiresCorrectToolForDrops().strength(1.75F, 10.0F);
    }

    /** {@code STONE_DECO_BRICK_PROPS}: o clínquer, vermelho, com som de tijolo do Nether. */
    private static BlockBehaviour.Properties clinker() {
        return stone(BlockSoundSets.NETHER_BRICKS, MapColor.COLOR_RED).requiresCorrectToolForDrops().strength(2.0F, 8.0F);
    }

    /** {@code STONE_DECO_GBRICK_PROPS}: o tijolo de escória, cinza, com som de tijolo do Nether. */
    private static BlockBehaviour.Properties slagBrick() {
        return stone(BlockSoundSets.NETHER_BRICKS, MapColor.STONE).requiresCorrectToolForDrops().strength(2.0F, 8.0F);
    }

    public static final RegistryObject<Block> SLAG_BRICK = register("slag_brick", Block::new, SWBlocks::slagBrick);
    public static final RegistryObject<Block> CLINKER_BRICK = register("clinker_brick", Block::new, SWBlocks::clinker);
    public static final RegistryObject<net.industrialnexus.steelworks.block.deco.VerticalFacingBlock> CLINKER_BRICK_SILL = register("clinker_brick_sill",
            net.industrialnexus.steelworks.block.deco.VerticalFacingBlock::new, SWBlocks::clinker);
    public static final RegistryObject<net.industrialnexus.steelworks.block.deco.HorizontalFacingBlock> CLINKER_BRICK_QUOIN = register("clinker_brick_quoin",
            net.industrialnexus.steelworks.block.deco.HorizontalFacingBlock::new, SWBlocks::clinker);
    public static final RegistryObject<net.industrialnexus.steelworks.block.deco.SlagGravelBlock> SLAG_GRAVEL = register("slag_gravel",
            net.industrialnexus.steelworks.block.deco.SlagGravelBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.SNARE).strength(0.6F).sound(BlockSoundSets.GRAVEL));
    public static final RegistryObject<net.industrialnexus.steelworks.block.deco.SlagGravelBlock> GRIT_SAND = register("grit_sand",
            net.industrialnexus.steelworks.block.deco.SlagGravelBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.SAND).instrument(NoteBlockInstrument.SNARE).strength(0.6F).sound(BlockSoundSets.GRAVEL));
    public static final RegistryObject<Block> HEMPCRETE = register("hempcrete", Block::new, SWBlocks::stoneDeco);
    public static final RegistryObject<Block> HEMPCRETE_BRICK = register("hempcrete_brick", Block::new, SWBlocks::stoneDecoBrick);
    public static final RegistryObject<Block> HEMPCRETE_BRICK_CRACKED = register("hempcrete_brick_cracked", Block::new, SWBlocks::stoneDecoBrick);
    public static final RegistryObject<Block> HEMPCRETE_CHISELED = register("hempcrete_chiseled", Block::new, SWBlocks::stoneDeco);
    public static final RegistryObject<Block> HEMPCRETE_PILLAR = register("hempcrete_pillar", Block::new, SWBlocks::stoneDeco);
    public static final RegistryObject<Block> CONCRETE_BRICK = register("concrete_brick", Block::new, SWBlocks::stoneDecoBrick);
    public static final RegistryObject<Block> CONCRETE_BRICK_CRACKED = register("concrete_brick_cracked", Block::new, SWBlocks::stoneDecoBrick);
    public static final RegistryObject<Block> CONCRETE_CHISELED = register("concrete_chiseled", Block::new, SWBlocks::stoneDeco);
    public static final RegistryObject<Block> CONCRETE_PILLAR = register("concrete_pillar", Block::new, SWBlocks::stoneDeco);
    public static final RegistryObject<Block> CONCRETE_TILE = register("concrete_tile", Block::new, SWBlocks::stoneDeco);
    /** {@code STONE_DECO_LEADED_PROPS}: resiste a explosões como obsidiana fraca; barra pérolas e frutas do coro. */
    public static final RegistryObject<Block> CONCRETE_LEADED = register("concrete_leaded", Block::new,
            () -> stone(BlockSoundSets.STONE, MapColor.STONE).requiresCorrectToolForDrops().strength(2.0F, 100.0F));
    /** {@code STONE_DECO_REINFORCED_PROPS}. */
    private static BlockBehaviour.Properties reinforced() {
        return stone(BlockSoundSets.STONE, MapColor.STONE).requiresCorrectToolForDrops().strength(20.0F, 1200.0F);
    }
    public static final RegistryObject<Block> CONCRETE_REINFORCED = register("concrete_reinforced", Block::new, SWBlocks::reinforced);
    public static final RegistryObject<Block> CONCRETE_REINFORCED_TILE = register("concrete_reinforced_tile", Block::new, SWBlocks::reinforced);
    /** {@code STONE_DECO_PROPS_NOT_SOLID} com opacidade 8: o vidro de escória deixa passar metade da luz. */
    public static final RegistryObject<Block> SLAG_GLASS = register("slag_glass", net.industrialnexus.steelworks.block.deco.SlagGlassBlock::new,
            () -> stone(BlockSoundSets.STONE, MapColor.STONE).requiresCorrectToolForDrops().strength(0.5F, 0.5F).noOcclusion());
    /** {@code PartialConcreteBlock}: as lâminas de concreto de 1, 4 e 12 px. */
    private static BlockBehaviour.Properties partialConcrete() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM).strength(2.0F, 20.0F).noOcclusion();
    }
    public static final RegistryObject<net.industrialnexus.steelworks.block.deco.PartialConcreteBlock> CONCRETE_SHEET = register("concrete_sheet",
            p -> new net.industrialnexus.steelworks.block.deco.PartialConcreteBlock(p, 1), SWBlocks::partialConcrete);
    public static final RegistryObject<net.industrialnexus.steelworks.block.deco.PartialConcreteBlock> CONCRETE_QUARTER = register("concrete_quarter",
            p -> new net.industrialnexus.steelworks.block.deco.PartialConcreteBlock(p, 4), SWBlocks::partialConcrete);
    public static final RegistryObject<net.industrialnexus.steelworks.block.deco.PartialConcreteBlock> CONCRETE_THREE_QUARTER = register("concrete_three_quarter",
            p -> new net.industrialnexus.steelworks.block.deco.PartialConcreteBlock(p, 12), SWBlocks::partialConcrete);
    /**
     * Concreto de secagem rápida ({@code concrete_sprayed}, fatia 8i): o que o lança-químicos faz com concreto líquido.
     * Quebra fácil e não deixa nada; a forma é de bloco cheio, o desenho é a bola da malha do IE.
     */
    public static final RegistryObject<Block> CONCRETE_SPRAYED = register("concrete_sprayed", Block::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM).strength(0.2F, 1.0F).noOcclusion());
    /** Lajes, escadas e muros ({@code registerSlab/Stairs/Wall}): as propriedades copiadas do bloco de origem. */
    public static final Map<String, RegistryObject<SlabBlock>> STONE_SLAB = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<StairBlock>> STONE_STAIRS = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<net.minecraft.world.level.block.WallBlock>> STONE_WALL = new LinkedHashMap<>();

    static {
        for (RegistryObject<Block> base : List.of(SLAG_BRICK, CLINKER_BRICK, HEMPCRETE, HEMPCRETE_BRICK, CONCRETE_BRICK, CONCRETE_TILE,
                CONCRETE_LEADED, CONCRETE_REINFORCED, CONCRETE_REINFORCED_TILE)) {
            String name = base.getId().getPath();
            STONE_SLAB.put(name, register(name + "_slab", SlabBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(base.get())));
        }
        for (RegistryObject<Block> base : List.of(SLAG_BRICK, CLINKER_BRICK, HEMPCRETE, HEMPCRETE_BRICK, CONCRETE, CONCRETE_BRICK, CONCRETE_TILE, CONCRETE_LEADED)) {
            String name = base.getId().getPath();
            STONE_STAIRS.put(name, register(name + "_stairs", p -> new StairBlock(base.get().defaultBlockState(), p) {},
                    () -> BlockBehaviour.Properties.ofFullCopy(base.get())));
            STONE_WALL.put(name, register(name + "_wall", net.minecraft.world.level.block.WallBlock::new,
                    () -> BlockBehaviour.Properties.ofFullCopy(base.get()).forceSolidOn()));
        }
    }

    // ── estruturas formadas ({@code IEMultiblockLogic.stone}) ───────────────────────────────
    public static final RegistryObject<StoneMultiblockBlock> COKE_OVEN = register("coke_oven",
            StoneMultiblockBlock.factory(27, () -> SWMultiblocks.COKE_OVEN, CokeOvenBlockEntity::new), SWBlocks::formedStone);
    public static final RegistryObject<StoneMultiblockBlock> CRUDE_BLAST_FURNACE = register("crude_blast_furnace",
            StoneMultiblockBlock.factory(27, () -> SWMultiblocks.CRUDE_BLAST_FURNACE, CrudeBlastFurnaceBlockEntity::new), SWBlocks::formedStone);
    public static final RegistryObject<StoneMultiblockBlock> ALLOY_KILN = register("alloy_kiln",
            StoneMultiblockBlock.factory(8, () -> SWMultiblocks.ALLOY_KILN, AlloyKilnBlockEntity::new), SWBlocks::formedStone);

    /** Desenhado pelo renderizador do mestre (a malha do IE tem rampas); sem oclusão, como no IE. */
    public static final RegistryObject<StoneMultiblockBlock> IMPROVED_BLAST_FURNACE = register("improved_blast_furnace",
            StoneMultiblockBlock.factory(36, () -> SWMultiblocks.IMPROVED_BLAST_FURNACE, ImprovedBlastFurnaceBlockEntity::new,
                    ImprovedBlastFurnaceShapes::shape, true), () -> formedStone().noOcclusion());

    /** Britador: estrutura de metal, desenhada pelo mestre como o aprimorado ({@code METAL_PROPERTIES_NO_OCCLUSION}). */
    public static final RegistryObject<StoneMultiblockBlock> CRUSHER = register("crusher",
            StoneMultiblockBlock.factory(45, () -> SWMultiblocks.CRUSHER, CrusherBlockEntity::new, CrusherShapes::shape, true),
            SWBlocks::metalNoOcclusion);
    /** Tanque de chapa e silo: chapa de ferro sobre pernas, desenhados pelo mestre ({@code METAL_PROPERTIES_NO_OCCLUSION}). */
    public static final RegistryObject<StoneMultiblockBlock> SHEETMETAL_TANK = register("sheetmetal_tank",
            StoneMultiblockBlock.factory(45, () -> SWMultiblocks.SHEETMETAL_TANK,
                    net.industrialnexus.steelworks.block.entity.SheetmetalTankBlockEntity::new,
                    net.industrialnexus.steelworks.multiblock.SiloTankShapes.TANK, true),
            SWBlocks::metalNoOcclusion);
    public static final RegistryObject<StoneMultiblockBlock> SILO = register("silo",
            StoneMultiblockBlock.factory(63, () -> SWMultiblocks.SILO, net.industrialnexus.steelworks.block.entity.SiloBlockEntity::new,
                    net.industrialnexus.steelworks.multiblock.SiloTankShapes.SILO, true),
            SWBlocks::metalNoOcclusion);

/**
     * Prensa de metal: estrutura de metal desenhada pelo mestre; as casas das esteiras têm só a esteira de altura
     * ({@code MetalPressShapes}).
     */
    public static final RegistryObject<StoneMultiblockBlock> METAL_PRESS = register("metal_press",
            StoneMultiblockBlock.factory(9, () -> SWMultiblocks.METAL_PRESS, net.industrialnexus.steelworks.block.entity.MetalPressBlockEntity::new,
                    local -> local.getY() == 1 && local.getX() % 2 == 0
                            ? net.minecraft.world.phys.shapes.Shapes.box(0.0, 0.0, 0.0, 1.0, 0.125, 1.0)
                            : net.minecraft.world.phys.shapes.Shapes.block(), true),
            SWBlocks::metalNoOcclusion);

    /** Prancheta automática: desenhada pelo mestre ({@code AutoWorkbenchShapes}). */
    public static final RegistryObject<StoneMultiblockBlock> AUTOMATED_WORKBENCH = register("automated_workbench",
            StoneMultiblockBlock.factory(18, () -> SWMultiblocks.AUTOMATED_WORKBENCH, net.industrialnexus.steelworks.block.entity.AutomatedWorkbenchBlockEntity::new,
                    net.industrialnexus.steelworks.multiblock.AutomatedWorkbenchShapes::shape, true),
            SWBlocks::metalNoOcclusion);
    /** Para-raios: desenhado pelo mestre ({@code LightningRodShapes}). */
    /** Espremedora: estrutura de metal desenhada pelo mestre ({@code SqueezerShapes}). */
    public static final RegistryObject<StoneMultiblockBlock> SQUEEZER = register("squeezer",
            StoneMultiblockBlock.factory(27, () -> SWMultiblocks.SQUEEZER, net.industrialnexus.steelworks.block.entity.SqueezerBlockEntity::new,
                    net.industrialnexus.steelworks.multiblock.SqueezerShapes::shape, true),
            SWBlocks::metalNoOcclusion);
    /** Fermentador de etanol (o id {@code fermenter} é o do IC2): estrutura de metal desenhada pelo mestre ({@code FermenterShapes}). */
    public static final RegistryObject<StoneMultiblockBlock> FERMENTER = register("ethanol_fermenter",
            StoneMultiblockBlock.factory(27, () -> SWMultiblocks.FERMENTER, net.industrialnexus.steelworks.block.entity.FermenterBlockEntity::new,
                    net.industrialnexus.steelworks.multiblock.FermenterShapes::shape, true),
            SWBlocks::metalNoOcclusion);
    /** Refinaria: estrutura de metal desenhada pelo mestre ({@code RefineryShapes}). */
    public static final RegistryObject<StoneMultiblockBlock> REFINERY = register("refinery",
            StoneMultiblockBlock.factory(45, () -> SWMultiblocks.REFINERY, net.industrialnexus.steelworks.block.entity.RefineryBlockEntity::new,
                    net.industrialnexus.steelworks.multiblock.RefineryShapes::shape, true),
            SWBlocks::metalNoOcclusion);
    /** Gerador a diesel: estrutura de metal desenhada pelo mestre, com a hélice do radiador ({@code DieselGeneratorShapes}). */
    public static final RegistryObject<StoneMultiblockBlock> DIESEL_GENERATOR = register("diesel_generator",
            StoneMultiblockBlock.factory(45, () -> SWMultiblocks.DIESEL_GENERATOR, net.industrialnexus.steelworks.block.entity.DieselGeneratorBlockEntity::new,
                    net.industrialnexus.steelworks.multiblock.DieselGeneratorShapes::shape, true),
            SWBlocks::metalNoOcclusion);
    /** Misturador: estrutura de metal desenhada pelo mestre, com a pá girando e o fluido na cuba ({@code MixerShapes}). */
    public static final RegistryObject<StoneMultiblockBlock> MIXER = register("mixer",
            StoneMultiblockBlock.factory(27, () -> SWMultiblocks.MIXER, net.industrialnexus.steelworks.block.entity.MixerBlockEntity::new,
                    net.industrialnexus.steelworks.multiblock.MixerShapes::shape, true),
            SWBlocks::metalNoOcclusion);
    /** Envasadora: estrutura de metal desenhada pelo mestre, com o elevador, o fluido no tanque e os itens na esteira. */
    public static final RegistryObject<StoneMultiblockBlock> BOTTLING_MACHINE = register("bottling_machine",
            StoneMultiblockBlock.factory(18, () -> SWMultiblocks.BOTTLING_MACHINE, net.industrialnexus.steelworks.block.entity.BottlingMachineBlockEntity::new,
                    net.industrialnexus.steelworks.multiblock.BottlingMachineShapes::shape, true),
            SWBlocks::metalNoOcclusion);
    public static final RegistryObject<StoneMultiblockBlock> ARC_FURNACE = register("arc_furnace",
            StoneMultiblockBlock.factory(125, () -> SWMultiblocks.ARC_FURNACE, net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity::new,
                    net.industrialnexus.steelworks.multiblock.ArcFurnaceShapes::shape, true),
            SWBlocks::metalNoOcclusion);
    public static final RegistryObject<StoneMultiblockBlock> ASSEMBLER = register("assembler",
            StoneMultiblockBlock.factory(27, () -> SWMultiblocks.ASSEMBLER, net.industrialnexus.steelworks.block.entity.AssemblerBlockEntity::new,
                    net.industrialnexus.steelworks.multiblock.AssemblerShapes::shape, true),
            SWBlocks::metalNoOcclusion);
    /** Escavadeira e a roda de caçambas que ela gira, desenhadas pelos mestres ({@code ExcavatorShapes}, {@code BucketWheelShapes}). */
    public static final RegistryObject<StoneMultiblockBlock> EXCAVATOR = register("excavator",
            StoneMultiblockBlock.factory(54, () -> SWMultiblocks.EXCAVATOR, net.industrialnexus.steelworks.block.entity.ExcavatorBlockEntity::new,
                    net.industrialnexus.steelworks.multiblock.ExcavatorShapes::shape, true),
            SWBlocks::metalNoOcclusion);
    public static final RegistryObject<StoneMultiblockBlock> BUCKET_WHEEL = register("bucket_wheel",
            StoneMultiblockBlock.factory(49, () -> SWMultiblocks.BUCKET_WHEEL, net.industrialnexus.steelworks.block.entity.BucketWheelBlockEntity::new,
                    net.industrialnexus.steelworks.multiblock.BucketWheelShapes::shape, true),
            SWBlocks::metalNoOcclusion);
    /** Observador ressonante (o {@code chunk_loader} do IE), desenhado pelo mestre ({@code ResonanzObserverShapes}). */
    public static final RegistryObject<StoneMultiblockBlock> RESONANZ_OBSERVER = register("resonanz_observer",
            StoneMultiblockBlock.factory(45, () -> SWMultiblocks.RESONANZ_OBSERVER, net.industrialnexus.steelworks.block.entity.ResonanzObserverBlockEntity::new,
                    net.industrialnexus.steelworks.multiblock.ResonanzObserverShapes::shape, true),
            SWBlocks::metalNoOcclusion);
    /** Isolador de passagem (fatia 7af), feito pelo martelo em dois conectores; sem item. */
    public static final RegistryObject<net.industrialnexus.steelworks.block.FeedthroughBlock> FEEDTHROUGH = register("feedthrough",
            net.industrialnexus.steelworks.block.FeedthroughBlock::new, () -> connector().dynamicShape().forceSolidOn());
    /** Estante de caixotes (fatia 7ae), desenhada pelo mestre ({@code ShelfShapes}). */
    public static final RegistryObject<StoneMultiblockBlock> SHELF = register("shelf",
            StoneMultiblockBlock.factory(32, () -> SWMultiblocks.SHELF, net.industrialnexus.steelworks.block.entity.ShelfBlockEntity::new,
                    net.industrialnexus.steelworks.multiblock.ShelfShapes::shape, true),
            SWBlocks::metalNoOcclusion);
    /** Torre de rádio (fatia 7aa), desenhada pelo mestre ({@code RadioTowerShapes}). */
    public static final RegistryObject<StoneMultiblockBlock> RADIO_TOWER = register("radio_tower",
            StoneMultiblockBlock.factory(570, () -> SWMultiblocks.RADIO_TOWER, net.industrialnexus.steelworks.block.entity.RadioTowerBlockEntity::new,
                    net.industrialnexus.steelworks.multiblock.RadioTowerShapes::shape, true),
            SWBlocks::metalNoOcclusion);
    public static final RegistryObject<StoneMultiblockBlock> LIGHTNING_ROD = register("lightning_rod",
            StoneMultiblockBlock.factory(27, () -> SWMultiblocks.LIGHTNING_ROD, net.industrialnexus.steelworks.block.entity.LightningRodBlockEntity::new,
                    net.industrialnexus.steelworks.multiblock.LightningRodShapes::shape, true),
            SWBlocks::metalNoOcclusion);
    /** Serraria: estrutura de metal desenhada pelo mestre ({@code SawmillShapes}). */
    public static final RegistryObject<StoneMultiblockBlock> SAWMILL = register("sawmill",
            StoneMultiblockBlock.factory(30, () -> SWMultiblocks.SAWMILL, net.industrialnexus.steelworks.block.entity.SawmillBlockEntity::new,
                    net.industrialnexus.steelworks.multiblock.SawmillShapes::shape, true),
            SWBlocks::metalNoOcclusion);

    // ── esteiras ({@code ConveyorBlock.PROPERTIES}) ────────────────────────────────────────
    public static final RegistryObject<net.industrialnexus.steelworks.block.conveyor.ConveyorBlock> CONVEYOR_BASIC = register("conveyor_basic",
            p -> new net.industrialnexus.steelworks.block.conveyor.ConveyorBlock(net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.Kind.BASIC, p),
            SWBlocks::metalNoOcclusion);
    public static final RegistryObject<net.industrialnexus.steelworks.block.conveyor.ConveyorBlock> CONVEYOR_REDSTONE = register("conveyor_redstone",
            p -> new net.industrialnexus.steelworks.block.conveyor.ConveyorBlock(net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.Kind.REDSTONE, p),
            SWBlocks::metalNoOcclusion);
    public static final RegistryObject<net.industrialnexus.steelworks.block.conveyor.ConveyorBlock> CONVEYOR_DROPPER = register("conveyor_dropper",
            p -> new net.industrialnexus.steelworks.block.conveyor.ConveyorBlock(net.industrialnexus.steelworks.block.conveyor.ConveyorBlock.Kind.DROPPER, p),
            SWBlocks::metalNoOcclusion);
    public static final RegistryObject<net.industrialnexus.steelworks.block.conveyor.VerticalConveyorBlock> CONVEYOR_VERTICAL = register("conveyor_vertical",
            net.industrialnexus.steelworks.block.conveyor.VerticalConveyorBlock::new, SWBlocks::metalNoOcclusion);
    public static final RegistryObject<net.industrialnexus.steelworks.block.conveyor.SplitterConveyorBlock> CONVEYOR_SPLITTER = register("conveyor_splitter",
            net.industrialnexus.steelworks.block.conveyor.SplitterConveyorBlock::new, SWBlocks::metalNoOcclusion);
    public static final RegistryObject<net.industrialnexus.steelworks.block.conveyor.ExtractConveyorBlock> CONVEYOR_EXTRACT = register("conveyor_extract",
            net.industrialnexus.steelworks.block.conveyor.ExtractConveyorBlock::new, SWBlocks::metalNoOcclusion);

    // ── aparelhos de metal ({@code METAL_PROPERTIES_NO_OCCLUSION}) ─────────────────────────
    public static final RegistryObject<PreheaterBlock> BLAST_FURNACE_PREHEATER = register("blast_furnace_preheater",
            PreheaterBlock::new, SWBlocks::metalNoOcclusion);
    /** Sonda de testemunho: três blocos de altura, como o pré-aquecedor. */
    public static final RegistryObject<net.industrialnexus.steelworks.block.SampleDrillBlock> SAMPLE_DRILL = register("sample_drill",
            net.industrialnexus.steelworks.block.SampleDrillBlock::new, SWBlocks::metalNoOcclusion);
    /** Redoma de cultivo: três blocos de altura, a planta cresce no do meio. */
    public static final RegistryObject<net.industrialnexus.steelworks.block.GardenClocheBlock> GARDEN_CLOCHE = register("garden_cloche",
            net.industrialnexus.steelworks.block.GardenClocheBlock::new, SWBlocks::metalNoOcclusion);
    /** O testemunho posto no chão ({@code STONE_DECO_PROPS_NOT_SOLID}): o item é o próprio testemunho. */
    public static final RegistryObject<net.industrialnexus.steelworks.block.CoresampleBlock> CORESAMPLE = register("coresample",
            net.industrialnexus.steelworks.block.CoresampleBlock::new, () -> BlockBehaviour.Properties.of()
                    .sound(BlockSoundSets.STONE).mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops().strength(0.5F, 0.5F).noOcclusion());

    // ── aparelhos de madeira ({@code STANDARD_WOOD_PROPERTIES_NO_OCCLUSION}, {@code DeskBlock.PROPERTIES}) ──────────
    public static final RegistryObject<CraftingTableBlock> ENGINEERS_CRAFTING_TABLE = register("engineers_crafting_table",
            CraftingTableBlock::new, () -> wood().noOcclusion());
    /** Desenhada pelo renderizador do mestre: a malha passa dos dois blocos e tem a luminária inclinada. */
    public static final RegistryObject<WorkbenchBlock> ENGINEERS_WORKBENCH = register("engineers_workbench",
            WorkbenchBlock::new, () -> wood().noOcclusion());
    /** A mesma mesa da prancheta ({@code DeskBlock}), desenhada pelo renderizador do mestre. */
    public static final RegistryObject<WorkbenchBlock> CIRCUIT_TABLE = register("circuit_table",
            p -> new WorkbenchBlock(p, net.industrialnexus.steelworks.block.entity.CircuitTableBlockEntity::new), () -> wood().noOcclusion());
    public static final RegistryObject<net.industrialnexus.steelworks.block.LogicUnitBlock> LOGIC_UNIT = register("logic_unit",
            net.industrialnexus.steelworks.block.LogicUnitBlock::new, SWBlocks::woodNoOcclusion);
    public static final RegistryObject<net.industrialnexus.steelworks.block.MachineInterfaceBlock> MACHINE_INTERFACE = register("machine_interface",
            net.industrialnexus.steelworks.block.MachineInterfaceBlock::new, SWBlocks::wood);

    // ── conectores e relés ({@code ConnectorBlock.PROPERTIES}) ────────────────────────────
    public static final Map<ConnectorKind, RegistryObject<ConnectorBlock>> CONNECTORS = new EnumMap<>(ConnectorKind.class);

    static {
        for (ConnectorKind kind : ConnectorKind.values()) {
            CONNECTORS.put(kind, register(kind.id(), p -> new ConnectorBlock(kind, p), SWBlocks::connector));
        }
    }

    // ── blocos de bobina ({@code DEFAULT_METAL_PROPERTIES}) ─────────────────────────────────
    public static final RegistryObject<Block> COIL_LV = register("coil_lv", Block::new, SWBlocks::metal);
    public static final RegistryObject<Block> COIL_MV = register("coil_mv", Block::new, SWBlocks::metal);
    public static final RegistryObject<Block> COIL_HV = register("coil_hv", Block::new, SWBlocks::metal);

    // ── transformadores ({@code ConnectorBlock.PROPERTIES}) ────────────────────────────────
    /** Fatia 7bj: o transformador de corrente ({@code EnergyMeterBlock}), dois blocos de altura. */
    public static final RegistryObject<net.industrialnexus.steelworks.block.CurrentTransformerBlock> CURRENT_TRANSFORMER = register("current_transformer",
            net.industrialnexus.steelworks.block.CurrentTransformerBlock::new, SWBlocks::connector);
    /** Fatia 7bi: o transformador de MT pendurado num poste ({@code PostTransformerBlock}); o item é o do transformador. */
    public static final RegistryObject<net.industrialnexus.steelworks.block.PostTransformerBlock> POST_TRANSFORMER = register("post_transformer",
            net.industrialnexus.steelworks.block.PostTransformerBlock::new, SWBlocks::connector);
    public static final RegistryObject<TransformerBlock> TRANSFORMER = register("transformer",
            p -> new TransformerBlock(false, p), SWBlocks::connector);
    public static final RegistryObject<TransformerBlock> TRANSFORMER_HV = register("transformer_hv",
            p -> new TransformerBlock(true, p), SWBlocks::connector);

    // ── disjuntores ──────────────────────────────────────────────────────────────────────
    public static final RegistryObject<BreakerBlock> BREAKER_SWITCH = register("breaker_switch",
            p -> new BreakerBlock(false, p), SWBlocks::connector);
    public static final RegistryObject<BreakerBlock> REDSTONE_BREAKER = register("redstone_breaker",
            p -> new BreakerBlock(true, p), SWBlocks::connector);

    // ── fios de redstone ─────────────────────────────────────────────────────────────────
    public static final RegistryObject<net.industrialnexus.steelworks.block.RedstoneConnectorBlock> CONNECTOR_REDSTONE = register("connector_redstone",
            net.industrialnexus.steelworks.block.RedstoneConnectorBlock::new, SWBlocks::connector);
    public static final RegistryObject<net.industrialnexus.steelworks.block.RedstoneProbeBlock> CONNECTOR_PROBE = register("connector_probe",
            net.industrialnexus.steelworks.block.RedstoneProbeBlock::new, SWBlocks::connector);
    public static final RegistryObject<net.industrialnexus.steelworks.block.RedstoneDeviceBlock> REDSTONE_STATE_CELL = register("redstone_state_cell",
            p -> new net.industrialnexus.steelworks.block.RedstoneDeviceBlock(p, net.industrialnexus.steelworks.block.RedstoneDeviceBlock.stateCellShapes(),
                    net.industrialnexus.steelworks.block.entity.RedstoneStateCellBlockEntity::new, false), SWBlocks::connector);
    public static final RegistryObject<net.industrialnexus.steelworks.block.RedstoneDeviceBlock> REDSTONE_TIMER = register("redstone_timer",
            p -> new net.industrialnexus.steelworks.block.RedstoneDeviceBlock(p, net.industrialnexus.steelworks.block.RedstoneDeviceBlock.timerShapes(),
                    net.industrialnexus.steelworks.block.entity.RedstoneTimerBlockEntity::new, true), SWBlocks::connector);
    public static final RegistryObject<net.industrialnexus.steelworks.block.RedstoneSwitchboardBlock> REDSTONE_SWITCHBOARD = register("redstone_switchboard",
            net.industrialnexus.steelworks.block.RedstoneSwitchboardBlock::new, SWBlocks::connector);
    public static final RegistryObject<net.industrialnexus.steelworks.block.BundledConnectorBlock> CONNECTOR_BUNDLED = register("connector_bundled",
            net.industrialnexus.steelworks.block.BundledConnectorBlock::new, SWBlocks::connector);

    // ── capacitores ──────────────────────────────────────────────────────────────────────
    public static final RegistryObject<CapacitorBlock> CAPACITOR_LV = register("capacitor_lv",
            p -> new CapacitorBlock(CapacitorBlock.Tier.LV, p), SWBlocks::metal);
    public static final RegistryObject<CapacitorBlock> CAPACITOR_MV = register("capacitor_mv",
            p -> new CapacitorBlock(CapacitorBlock.Tier.MV, p), SWBlocks::metal);
    public static final RegistryObject<CapacitorBlock> CAPACITOR_HV = register("capacitor_hv",
            p -> new CapacitorBlock(CapacitorBlock.Tier.HV, p), SWBlocks::metal);
    public static final RegistryObject<CapacitorBlock> CAPACITOR_CREATIVE = register("capacitor_creative",
            p -> new CapacitorBlock(CapacitorBlock.Tier.CREATIVE, p), SWBlocks::metal);

    // ── barris (12 baldes; cima e baixo configuráveis) ──────────────────────────────────────
    public static final RegistryObject<net.industrialnexus.steelworks.block.BarrelBlock> WOODEN_BARREL = register("wooden_barrel",
            p -> new net.industrialnexus.steelworks.block.BarrelBlock(false, p), SWBlocks::wood);
    /** Fatia 7ab: os caixotes; o reforçado aguenta explosões ({@code IEBlocks.WoodenDevices}). */
    /** Fatia 7ah: a mesa giratória. */
    public static final RegistryObject<net.industrialnexus.steelworks.block.TurntableBlock> TURNTABLE = register("turntable",
            net.industrialnexus.steelworks.block.TurntableBlock::new, SWBlocks::wood);
    /** Fatia 7ai: o roteador de itens. */
    public static final RegistryObject<net.industrialnexus.steelworks.block.SorterBlock> SORTER = register("sorter",
            net.industrialnexus.steelworks.block.SorterBlock::new, SWBlocks::wood);
    /** Fatia 7al: as calhas de chapa, de metal e coloridas ({@code METAL_PROPERTIES_DYNAMIC}). */
    public static final Map<String, RegistryObject<net.industrialnexus.steelworks.block.ChuteBlock>> CHUTES = new LinkedHashMap<>();

    static {
        List<String> kinds = new ArrayList<>(List.of("iron", "steel", "aluminum", "copper"));
        kinds.addAll(COLORS);
        for (String kind : kinds) {
            CHUTES.put(kind, register("chute_" + kind, net.industrialnexus.steelworks.block.ChuteBlock::new, () -> metalNoOcclusion().dynamicShape()));
        }
    }

    /** Fatia 7av: a bobina de Tesla do IE ({@code METAL_PROPERTIES_DYNAMIC}; tesla_coil é a do IC2). */
    public static final RegistryObject<net.industrialnexus.steelworks.block.TeslaCoilBlock> TESLA_COIL = register("large_tesla_coil",
            net.industrialnexus.steelworks.block.TeslaCoilBlock::new,
            // a ponta não tem entidade: sem isto o pistão a empurraria e a base sumiria sem dar item
            () -> metalNoOcclusion().dynamicShape().pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE));
    /** Fatia 8p: a torreta lança-químicos (como a de balas). */
    public static final RegistryObject<net.industrialnexus.steelworks.block.TurretBlock> TURRET_CHEM = register("turret_chem",
            p -> new net.industrialnexus.steelworks.block.TurretBlock(net.industrialnexus.steelworks.block.entity.TurretChemBlockEntity::new, p),
            () -> metalNoOcclusion().dynamicShape().pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE));
    /** Fatia 8o: a torreta de balas ({@code METAL_PROPERTIES_DYNAMIC}; a parte de cima não tem entidade, então não vai no pistão). */
    public static final RegistryObject<net.industrialnexus.steelworks.block.TurretBlock> TURRET_GUN = register("turret_gun",
            p -> new net.industrialnexus.steelworks.block.TurretBlock(net.industrialnexus.steelworks.block.entity.TurretGunBlockEntity::new, p),
            () -> metalNoOcclusion().dynamicShape().pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE));
    /** Fatia 7au: o arame farpado ({@code ConnectorBlock.PROPERTIES}: a forma de colisão olha os vizinhos). */
    public static final RegistryObject<net.industrialnexus.steelworks.block.RazorWireBlock> RAZOR_WIRE = register("razor_wire",
            net.industrialnexus.steelworks.block.RazorWireBlock::new, () -> connector().dynamicShape());
    /** Fatia 7at: o holofote ({@code ConnectorBlock.PROPERTIES}, com luz quando aceso). */
    public static final RegistryObject<net.industrialnexus.steelworks.block.FloodlightBlock> FLOODLIGHT = register("floodlight",
            net.industrialnexus.steelworks.block.FloodlightBlock::new,
            () -> connector().lightLevel(state -> state.getValue(net.industrialnexus.steelworks.block.FloodlightBlock.ACTIVE) ? 15 : 0));
    /** Fatia 7at: a luz falsa do holofote ({@code FakeLightBlock.PROPERTIES}): ar que brilha. */
    public static final RegistryObject<net.industrialnexus.steelworks.block.FakeLightBlock> FAKE_LIGHT = register("fake_light",
            net.industrialnexus.steelworks.block.FakeLightBlock::new, () -> BlockBehaviour.Properties.of()
                    .replaceable().air().noOcclusion().noCollision().noLootTable().pushReaction(PushReaction.POPPED).lightLevel(state -> 15));
    /** Fatia 7as: a lanterna elétrica ({@code ConnectorBlock.PROPERTIES}, com a luz da lanterna acesa). */
    public static final RegistryObject<net.industrialnexus.steelworks.block.ElectricLanternBlock> ELECTRIC_LANTERN = register("electric_lantern",
            net.industrialnexus.steelworks.block.ElectricLanternBlock::new,
            () -> connector().lightLevel(state -> state.getValue(net.industrialnexus.steelworks.block.ElectricLanternBlock.ACTIVE) ? 15 : 0));
    /** Fatia 7ar: a sirene de alerta ({@code ConnectorBlock.PROPERTIES}). */
    public static final RegistryObject<net.industrialnexus.steelworks.block.SirenBlock> SIREN = register("siren",
            net.industrialnexus.steelworks.block.SirenBlock::new, SWBlocks::connector);
    /** Fatia 7aq: o eletroímã ({@code DEFAULT_METAL_PROPERTIES}). */
    public static final RegistryObject<net.industrialnexus.steelworks.block.ElectromagnetBlock> ELECTROMAGNET = register("electromagnet",
            net.industrialnexus.steelworks.block.ElectromagnetBlock::new, SWBlocks::metal);
    /** Fatia 7ap: a estação de carga ({@code METAL_PROPERTIES_NO_OCCLUSION}). */
    public static final RegistryObject<net.industrialnexus.steelworks.block.ChargingStationBlock> CHARGING_STATION = register("charging_station",
            net.industrialnexus.steelworks.block.ChargingStationBlock::new, SWBlocks::metalNoOcclusion);
    /** Fatia 7ao: a cortina de tiras ({@code StripCurtainBlock.PROPERTIES}: lã, queima, 0,8). */
    public static final RegistryObject<net.industrialnexus.steelworks.block.StripCurtainBlock> STRIP_CURTAIN = register("strip_curtain",
            net.industrialnexus.steelworks.block.StripCurtainBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOL).ignitedByLava().sound(BlockSoundSets.WOOL).strength(0.8F).noOcclusion());
    /** Fatia 7an: a válvula de cano ({@code METAL_PROPERTIES_NO_OCCLUSION}). */
    public static final RegistryObject<net.industrialnexus.steelworks.block.PipeValveBlock> PIPE_VALVE = register("pipe_valve",
            net.industrialnexus.steelworks.block.PipeValveBlock::new, SWBlocks::metalNoOcclusion);
    /** Fatia 7am: a escotilha de itens ({@code METAL_PROPERTIES_NO_OCCLUSION}). */
    public static final RegistryObject<net.industrialnexus.steelworks.block.HatchBlock> ITEM_HATCH = register("item_hatch",
            net.industrialnexus.steelworks.block.HatchBlock::new, SWBlocks::metalNoOcclusion);
    /** Fatia 7ak: o loteador de itens. */
    public static final RegistryObject<net.industrialnexus.steelworks.block.ItemBatcherBlock> ITEM_BATCHER = register("item_batcher",
            net.industrialnexus.steelworks.block.ItemBatcherBlock::new, SWBlocks::wood);
    /** Fatia 7aj: o roteador de fluidos. */
    public static final RegistryObject<net.industrialnexus.steelworks.block.FluidSorterBlock> FLUID_SORTER = register("fluid_sorter",
            net.industrialnexus.steelworks.block.FluidSorterBlock::new, SWBlocks::wood);
    public static final RegistryObject<net.industrialnexus.steelworks.block.CrateBlock> CRATE = register("crate",
            net.industrialnexus.steelworks.block.CrateBlock::new, SWBlocks::wood);
    public static final RegistryObject<net.industrialnexus.steelworks.block.CrateBlock> REINFORCED_CRATE = register("reinforced_crate",
            net.industrialnexus.steelworks.block.CrateBlock::new,
            () -> wood().strength(2.0F, 1200.0F));
    /** Fatia 8n: a caixa de ferramentas posta ({@code METAL_PROPERTIES_NO_OVERLAY} com forma dinâmica). */
    public static final RegistryObject<net.industrialnexus.steelworks.block.ToolboxBlock> TOOLBOX_BLOCK = register("toolbox_block",
            net.industrialnexus.steelworks.block.ToolboxBlock::new, () -> metalNoOverlay().dynamicShape());
    public static final RegistryObject<net.industrialnexus.steelworks.block.BarrelBlock> METAL_BARREL = register("metal_barrel",
            p -> new net.industrialnexus.steelworks.block.BarrelBlock(true, p), SWBlocks::metal);
    public static final RegistryObject<net.industrialnexus.steelworks.block.FluidPipeBlock> FLUID_PIPE = register("fluid_pipe",
            net.industrialnexus.steelworks.block.FluidPipeBlock::new, () -> metal().noOcclusion().dynamicShape());
    /** A bomba de fluido do IE ({@code METAL_PROPERTIES_DYNAMIC}); {@code fluid_pump} é a do Following Machines. */
    public static final RegistryObject<net.industrialnexus.steelworks.block.FluidPumpBlock> PRESSURE_PUMP = register("pressure_pump",
            net.industrialnexus.steelworks.block.FluidPumpBlock::new, () -> metalNoOcclusion().dynamicShape());
    public static final RegistryObject<net.industrialnexus.steelworks.block.FluidPlacerBlock> FLUID_PLACER = register("fluid_placer",
            net.industrialnexus.steelworks.block.FluidPlacerBlock::new, SWBlocks::metalNoOcclusion);

    // ── cinética: dínamo, roda d'água e moinho de vento ───────────────────────────────────
    public static final RegistryObject<DynamoBlock> DYNAMO = register("dynamo", DynamoBlock::new, SWBlocks::metal);
    /** {@code STANDARD_WOOD_PROPERTIES_NO_OCCLUSION}: as malhas passam do bloco e não tapam nada. */
    public static final RegistryObject<WatermillBlock> WATERMILL = register("watermill", WatermillBlock::new, SWBlocks::woodNoOcclusion);
    public static final RegistryObject<WindmillBlock> WINDMILL = register("windmill", WindmillBlock::new, SWBlocks::woodNoOcclusion);
    public static final RegistryObject<ThermoelectricBlock> THERMOELECTRIC_GENERATOR = register("thermoelectric_generator",
            ThermoelectricBlock::new, SWBlocks::metal);
    public static final RegistryObject<FurnaceHeaterBlock> FURNACE_HEATER = register("furnace_heater", FurnaceHeaterBlock::new, SWBlocks::metal);

    // ── decoração de metal ({@code IEBlocks.MetalDecoration}) ─────────────────────────────
    /** {@code Lib.BlockSetTypes.STEEL}: abre com a mão, não com carga de vento, sons de ferro. */
    public static final BlockSetType STEEL_SET = new BlockSetType(true, false, false, BlockSetType.PressurePlateSensitivity.MOBS,
            BlockSoundSets.METAL, SoundEvents.IRON_DOOR_CLOSE, SoundEvents.IRON_DOOR_OPEN, SoundEvents.IRON_TRAPDOOR_CLOSE,
            SoundEvents.IRON_TRAPDOOR_OPEN, SoundEvents.METAL_PRESSURE_PLATE_CLICK_OFF, SoundEvents.METAL_PRESSURE_PLATE_CLICK_ON,
            SoundEvents.STONE_BUTTON_CLICK_OFF, SoundEvents.STONE_BUTTON_CLICK_ON);
    /** O portão do IE leva os sons da porta de cobre. */
    private static final WoodType METAL_GATE = new WoodType("industrialnexus_metal", STEEL_SET, BlockSoundSets.METAL, BlockSoundSets.METAL,
            SoundEvents.COPPER_DOOR_CLOSE, SoundEvents.COPPER_DOOR_OPEN);

    public static final RegistryObject<Block> GENERATOR_BLOCK = register("generator_block", Block::new, SWBlocks::metal);
    public static final RegistryObject<Block> RADIATOR_BLOCK = register("radiator_block", Block::new, SWBlocks::metal);
    public static final RegistryObject<Block> RESONANZ_ENGINEERING = register("resonanz_engineering", Block::new, SWBlocks::metal);
    public static final RegistryObject<FenceBlock> STEEL_FENCE = register("steel_fence", FenceBlock::new, SWBlocks::metalNoOverlay);
    public static final RegistryObject<FenceGateBlock> STEEL_FENCE_GATE = register("steel_fence_gate",
            p -> new FenceGateBlock(METAL_GATE, p), SWBlocks::metalNoOverlay);
    public static final RegistryObject<FenceBlock> ALUMINUM_FENCE = register("aluminum_fence", FenceBlock::new, SWBlocks::metalNoOverlay);
    public static final RegistryObject<FenceGateBlock> ALUMINUM_FENCE_GATE = register("aluminum_fence_gate",
            p -> new FenceGateBlock(METAL_GATE, p), SWBlocks::metalNoOverlay);
    public static final RegistryObject<MetalLadderBlock> METAL_LADDER = register("metal_ladder",
            p -> new MetalLadderBlock(MetalLadderBlock.CoverType.NONE, p), SWBlocks::metalNoOcclusion);
    public static final RegistryObject<MetalLadderBlock> METAL_LADDER_STEEL = register("metal_ladder_steel",
            p -> new MetalLadderBlock(MetalLadderBlock.CoverType.STEEL, p), SWBlocks::metalNoOcclusion);
    public static final RegistryObject<MetalLadderBlock> METAL_LADDER_ALUMINUM = register("metal_ladder_aluminum",
            p -> new MetalLadderBlock(MetalLadderBlock.CoverType.ALUMINUM, p), SWBlocks::metalNoOcclusion);
    /** Andaimes de aço e de alumínio: comum, gradeado e tratado, cada um com laje e escada. */
    public static final Map<String, RegistryObject<MetalScaffoldingBlock>> SCAFFOLDING = new LinkedHashMap<>();

    static {
        for (String metal : List.of("steel", "aluminum")) {
            for (String type : List.of("", "_grate", "_treated")) {
                String name = metal + "_scaffolding" + type;
                RegistryObject<MetalScaffoldingBlock> base = register(name, MetalScaffoldingBlock::new, SWBlocks::metalNoOcclusion);
                SCAFFOLDING.put(name, base);
                register(name + "_slab", MetalScaffoldingSlabBlock::new, SWBlocks::metalNoOcclusion);
                register(name + "_stairs", p -> new StairBlock(base.get().defaultBlockState(), p) {}, SWBlocks::metalNoOcclusion);
            }
        }
    }

    /** Passarelas de aço e de alumínio, com as escadas (fatia 7ad); a grade se tinge. */
    public static final RegistryObject<net.industrialnexus.steelworks.block.deco.CatwalkBlock> STEEL_CATWALK = register("steel_catwalk",
            p -> new net.industrialnexus.steelworks.block.deco.CatwalkBlock(true, p), SWBlocks::metalNoOcclusion);
    public static final RegistryObject<net.industrialnexus.steelworks.block.deco.CatwalkStairsBlock> STEEL_CATWALK_STAIRS = register("steel_catwalk_stairs",
            p -> new net.industrialnexus.steelworks.block.deco.CatwalkStairsBlock(true, p), SWBlocks::metalNoOcclusion);
    public static final RegistryObject<net.industrialnexus.steelworks.block.deco.CatwalkBlock> ALUMINUM_CATWALK = register("aluminum_catwalk",
            p -> new net.industrialnexus.steelworks.block.deco.CatwalkBlock(true, p), SWBlocks::metalNoOcclusion);
    public static final RegistryObject<net.industrialnexus.steelworks.block.deco.CatwalkStairsBlock> ALUMINUM_CATWALK_STAIRS = register("aluminum_catwalk_stairs",
            p -> new net.industrialnexus.steelworks.block.deco.CatwalkStairsBlock(true, p), SWBlocks::metalNoOcclusion);

    public static final RegistryObject<WindowBlock> STEEL_WINDOW = register("steel_window", WindowBlock::new, SWBlocks::metalNoOcclusion);
    public static final RegistryObject<WindowBlock> ALUMINUM_WINDOW = register("aluminum_window", WindowBlock::new, SWBlocks::metalNoOcclusion);
    /** Vidro blindado: dureza 20 e resistência 1.200, como o IE. */
    public static final RegistryObject<WindowBlock> REINFORCED_WINDOW = register("reinforced_window", WindowBlock::new,
            () -> metalNoOcclusion().strength(20.0F, 1200.0F));
    public static final RegistryObject<SteelDoorBlock> STEEL_DOOR = register("steel_door", p -> new SteelDoorBlock(STEEL_SET, p),
            () -> metalNoOcclusion().pushReaction(PushReaction.POPPED));
    public static final RegistryObject<SteelTrapDoorBlock> STEEL_TRAPDOOR = register("steel_trapdoor", p -> new SteelTrapDoorBlock(STEEL_SET, p),
            SWBlocks::metalNoOcclusion);

    // ── fatia 7az: o resto da madeira tratada ({@code IEBlocks.WoodenDecoration}) ───────────────────
    /**
     * {@code Lib.BlockSetTypes.TREATED_WOOD} e {@code Lib.WoodTypes.TREATED_WOOD} são o {@code new BlockSetType(nome)} do
     * IE, que tem os valores e os sons do carvalho: abre com a mão, com carga de vento e com flecha no botão.
     */
    public static final RegistryObject<FenceGateBlock> TREATED_FENCE_GATE = register("treated_fence_gate",
            p -> new FenceGateBlock(net.minecraft.world.level.block.state.properties.WoodType.OAK, p), SWBlocks::woodNoOverlay);
    public static final RegistryObject<MetalScaffoldingBlock> TREATED_SCAFFOLD = register("treated_scaffold", MetalScaffoldingBlock::new,
            SWBlocks::woodNoOcclusion);
    public static final RegistryObject<WindowBlock> TREATED_WINDOW = register("treated_window", WindowBlock::new, SWBlocks::woodNoOcclusion);
    public static final RegistryObject<net.minecraft.world.level.block.DoorBlock> TREATED_DOOR = register("treated_door",
            p -> new net.minecraft.world.level.block.DoorBlock(BlockSetType.DEFAULT_WOOD, p), SWBlocks::woodNoOcclusion);
    public static final RegistryObject<net.minecraft.world.level.block.DoorBlock> TREATED_DOOR_FRAMED = register("treated_door_framed",
            p -> new net.minecraft.world.level.block.DoorBlock(BlockSetType.DEFAULT_WOOD, p), SWBlocks::woodNoOcclusion);
    public static final RegistryObject<net.minecraft.world.level.block.TrapDoorBlock> TREATED_TRAPDOOR = register("treated_trapdoor",
            p -> new net.minecraft.world.level.block.TrapDoorBlock(BlockSetType.DEFAULT_WOOD, p), SWBlocks::woodNoOcclusion);
    public static final RegistryObject<net.minecraft.world.level.block.TrapDoorBlock> TREATED_TRAPDOOR_FRAMED = register("treated_trapdoor_framed",
            p -> new net.minecraft.world.level.block.TrapDoorBlock(BlockSetType.DEFAULT_WOOD, p), SWBlocks::woodNoOcclusion);
    /** Aglomerado: dureza 1,25 e resistência 1, como o IE. */
    public static final RegistryObject<Block> FIBERBOARD = register("fiberboard", Block::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).ignitedByLava().instrument(NoteBlockInstrument.BASS).strength(1.25F, 1.0F));
    public static final RegistryObject<net.industrialnexus.steelworks.block.deco.SawdustBlock> SAWDUST = register("sawdust",
            net.industrialnexus.steelworks.block.deco.SawdustBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.SAND).ignitedByLava().instrument(NoteBlockInstrument.BASS)
                    .sound(BlockSoundSets.SAND).strength(0.5F).noCollision().noOcclusion());

    // ── fatia 7ba: suportes de parede ({@code IEBlocks.BlockEntry.wallmount}) ─────────────────────────────────
    public static final RegistryObject<WallmountBlock> TREATED_WALLMOUNT = register("treated_wallmount", WallmountBlock::new, SWBlocks::woodNoOverlay);
    public static final RegistryObject<WallmountBlock> STEEL_WALLMOUNT = register("steel_wallmount", WallmountBlock::new, SWBlocks::metalNoOverlay);
    public static final RegistryObject<WallmountBlock> ALUMINUM_WALLMOUNT = register("aluminum_wallmount", WallmountBlock::new, SWBlocks::metalNoOverlay);

    // ── fatia 7bd: placas ({@code IEBlocks.SignHolder} e {@code Lib.WoodTypes}) ─────────────────────────────
    /** Os três tipos de «madeira» das placas; o nome diz a textura da tela de edição (gui/signs/steelworks/...). */
    public static final WoodType TREATED_WOOD_TYPE = new WoodType("industrialnexus:steelworks/treated_wood", BlockSetType.DEFAULT_WOOD);
    public static final WoodType STEEL_TYPE = new WoodType("industrialnexus:steelworks/steel", STEEL_SET);
    /** {@code Lib.BlockSetTypes.ALUMINUM} é igual ao de aço. */
    public static final WoodType ALUMINUM_TYPE = new WoodType("industrialnexus:steelworks/aluminum", STEEL_SET);
    /** A variante de parede de cada placa com item (a de pé e a pendurada no teto), para o item pôr uma ou outra. */
    public static final Map<String, RegistryObject<? extends Block>> WALL_VARIANTS = new LinkedHashMap<>();
    public static final SignSet TREATED_WOOD_SIGNS = signs("treated_wood", TREATED_WOOD_TYPE, 1.0F, MapColor.WOOD, NoteBlockInstrument.BASS, true);
    public static final SignSet STEEL_SIGNS = signs("steel", STEEL_TYPE, 3.0F, MapColor.METAL, NoteBlockInstrument.IRON_XYLOPHONE, false);
    public static final SignSet ALUMINUM_SIGNS = signs("aluminum", ALUMINUM_TYPE, 3.0F, MapColor.METAL, NoteBlockInstrument.IRON_XYLOPHONE, false);

    /** As quatro placas de um material: de pé, na parede, pendurada no teto e pendurada na parede. */
    public record SignSet(RegistryObject<StandingSignBlock> sign, RegistryObject<WallSignBlock> wall,
                          RegistryObject<CeilingHangingSignBlock> hanging, RegistryObject<WallHangingSignBlock> wallHanging) {
        public List<Block> all() {
            return List.of(sign.get(), wall.get(), hanging.get(), wallHanging.get());
        }
    }

    /** {@code SignHolder.of}: a de parede cai como a de pé e tem o nome dela ({@code dropsLike}). */
    private static SignSet signs(String wood, WoodType type, float strength, MapColor color, NoteBlockInstrument instrument, boolean ignite) {
        RegistryObject<StandingSignBlock> sign = register(wood + "_sign", p -> new StandingSignBlock(type, p),
                () -> signProperties(strength, color, instrument, ignite));
        RegistryObject<WallSignBlock> wall = register(wood + "_wall_sign", p -> new WallSignBlock(type, p),
                () -> signProperties(strength, color, instrument, ignite).overrideLootTable(sign.get().getLootTable())
                        .overrideDescription(sign.get().getDescriptionId()));
        RegistryObject<CeilingHangingSignBlock> hanging = register(wood + "_hanging_sign", p -> new CeilingHangingSignBlock(type, p),
                () -> signProperties(strength, color, instrument, ignite));
        RegistryObject<WallHangingSignBlock> wallHanging = register(wood + "_wall_hanging_sign", p -> new WallHangingSignBlock(type, p),
                () -> signProperties(strength, color, instrument, ignite).overrideLootTable(hanging.get().getLootTable())
                        .overrideDescription(hanging.get().getDescriptionId()));
        WALL_VARIANTS.put(wood + "_sign", wall);
        WALL_VARIANTS.put(wood + "_hanging_sign", wallHanging);
        return new SignSet(sign, wall, hanging, wallHanging);
    }

    private static BlockBehaviour.Properties signProperties(float strength, MapColor color, NoteBlockInstrument instrument, boolean ignite) {
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of().mapColor(color).instrument(instrument).strength(strength)
                .forceSolidOn().noCollision();
        return ignite ? props.ignitedByLava() : props;
    }

    // ── fatia 7bh: braços estruturais (a forma depende do lugar na rampa: {@code METAL_PROPERTIES_DYNAMIC}) ──────
    public static final RegistryObject<net.industrialnexus.steelworks.block.StructuralArmBlock> STEEL_SLOPE = register("steel_slope",
            net.industrialnexus.steelworks.block.StructuralArmBlock::new, () -> metalNoOcclusion().dynamicShape());
    public static final RegistryObject<net.industrialnexus.steelworks.block.StructuralArmBlock> ALUMINUM_SLOPE = register("aluminum_slope",
            net.industrialnexus.steelworks.block.StructuralArmBlock::new, () -> metalNoOcclusion().dynamicShape());

    // ── fatia 7bk: balão ({@code BalloonBlock.PROPERTIES}: pano, ilumina 13) ──────────────────────────────────────
    public static final RegistryObject<net.industrialnexus.steelworks.block.BalloonBlock> BALLOON = register("balloon",
            net.industrialnexus.steelworks.block.BalloonBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).ignitedByLava()
                    .sound(BlockSoundSets.WOOL).strength(0.8F).lightLevel(state -> 13).noOcclusion());

    // ── fatia 7bf: estante de plantas ─────────────────────────────────────────────────────────────────────────
    public static final RegistryObject<net.industrialnexus.steelworks.block.BlueprintShelfBlock> BLUEPRINT_SHELF = register("blueprint_shelf",
            net.industrialnexus.steelworks.block.BlueprintShelfBlock::new, SWBlocks::woodNoOcclusion);

    // ── fatia 7be: barril de pólvora (dureza 2, resistência 0: qualquer explosão o acende) ──────────────────────
    public static final RegistryObject<net.industrialnexus.steelworks.block.GunpowderBarrelBlock> GUNPOWDER_BARREL = register("gunpowder_barrel",
            net.industrialnexus.steelworks.block.GunpowderBarrelBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).ignitedByLava()
                    .instrument(NoteBlockInstrument.BASS).sound(BlockSoundSets.WOOD).strength(2.0F, 0.0F));

    // ── fatia 7bc: almofada de salto e cânhamo no vaso ──────────────────────────────────────────────────
    public static final RegistryObject<CushionBlock> CUSHION = register("cushion", CushionBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).ignitedByLava().sound(BlockSoundSets.WOOL).strength(0.8F));
    /** {@code PottedHempBlock}: o vaso com o pé de cânhamo, que nasce da semente posta no vaso vazio. */
    public static final RegistryObject<net.minecraft.world.level.block.FlowerPotBlock> POTTED_HEMP = register("potted_hemp",
            p -> new net.minecraft.world.level.block.FlowerPotBlock(HEMP.get(), p),
            () -> BlockBehaviour.Properties.of().pushReaction(PushReaction.POPPED).strength(0.0F).noOcclusion());

    // ── fatia 7bb: postes ({@code IEBlocks.BlockEntry.post}: forma que muda e não vai com pistão) ───────────────
    public static final RegistryObject<PostBlock> TREATED_POST = register("treated_post", PostBlock::new,
            () -> woodNoOverlay().dynamicShape().pushReaction(PushReaction.IMMOVEABLE));
    public static final RegistryObject<PostBlock> STEEL_POST = register("steel_post", PostBlock::new,
            () -> metalNoOverlay().dynamicShape().pushReaction(PushReaction.IMMOVEABLE));
    public static final RegistryObject<PostBlock> ALUMINUM_POST = register("aluminum_post", PostBlock::new,
            () -> metalNoOverlay().dynamicShape().pushReaction(PushReaction.IMMOVEABLE));
    /** Os 23 ícones do {@code WarningSignIcon}, na ordem do IE. */
    public static final List<String> WARNING_SIGN_ICONS = List.of("attention", "magnet", "cold", "electric", "hot", "fire", "falling",
            "sound", "ear_defenders", "cat", "villager", "turret", "creeper", "shrieker", "warden", "arrow_up", "arrow_down", "arrow_left",
            "arrow_right", "arrow_double_up", "arrow_double_down", "arrow_double_left", "arrow_double_right");
    public static final Map<String, RegistryObject<WarningSignBlock>> WARNING_SIGNS = new LinkedHashMap<>();

    static {
        for (String icon : WARNING_SIGN_ICONS) {
            WARNING_SIGNS.put(icon, register("warning_sign_" + icon, WarningSignBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .sound(BlockSoundSets.METAL)
                    .strength(3.0F, 15.0F)
                    .requiresCorrectToolForDrops()
                    .isViewBlocking((state, level, pos, box) -> false)
                    .lightLevel(state -> state.getValue(WarningSignBlock.GLOWING) ? 9 : 0)));
        }
    }

    public static final RegistryObject<LampBlock> LANTERN = register("lantern", LampBlock::lantern, SWBlocks::lamp);
    public static final RegistryObject<LampBlock> CAGELAMP = register("cagelamp", LampBlock::cagelamp, SWBlocks::lamp);

    private SWBlocks() {}

    /** {@code LanternBlock.PROPERTIES} e {@code CagelampBlock.PROPERTIES} (a luz vem do estado). */
    private static BlockBehaviour.Properties lamp() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .sound(BlockSoundSets.METAL)
                .strength(3.0F, 15.0F)
                .noOcclusion();
    }

    /** {@code METAL_PROPERTIES_NO_OVERLAY}. */
    private static BlockBehaviour.Properties metalNoOverlay() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .sound(BlockSoundSets.METAL)
                .strength(3.0F, 15.0F)
                .requiresCorrectToolForDrops()
                .isViewBlocking((state, level, pos, box) -> false);
    }

    /** {@code ConnectorBlock.PROPERTIES}: metal, sem oclusão, e o pistão não empurra. */
    private static BlockBehaviour.Properties connector() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .sound(BlockSoundSets.METAL)
                .strength(3.0F, 15.0F)
                .noOcclusion()
                .pushReaction(PushReaction.IMMOVEABLE);
    }

    /** {@code DEFAULT_METAL_PROPERTIES}. */
    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .sound(BlockSoundSets.METAL)
                .requiresCorrectToolForDrops()
                .strength(3.0F, 15.0F);
    }

    private static BlockBehaviour.Properties glass() {
        return BlockBehaviour.Properties.of()
                .sound(BlockSoundSets.STONE)
                .mapColor(MapColor.STONE)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops()
                .strength(0.5F, 0.5F)
                .noOcclusion();
    }

    private static BlockBehaviour.Properties metalNoOcclusion() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .sound(BlockSoundSets.METAL)
                .strength(3.0F, 15.0F)
                .requiresCorrectToolForDrops()
                .isViewBlocking((state, level, pos, box) -> false)
                .noOcclusion()
                .forceSolidOn();
    }

    private static BlockBehaviour.Properties formedStone() {
        return BlockBehaviour.Properties.of()
                .sound(BlockSoundSets.NETHER_BRICKS)
                .mapColor(MapColor.STONE)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .forceSolidOn()
                .strength(2.0F, 20.0F);
    }

    /** Blocos que têm item, na ordem em que entram na aba do criativo. */
    public static List<RegistryObject<? extends Block>> withItems() {
        return Collections.unmodifiableList(ORDER);
    }

    private static RegistryObject<Block> ore(String name) {
        return register(name, Block::new, () -> BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .sound(BlockSoundSets.STONE)
                .strength(3.0F, 3.0F)
                .requiresCorrectToolForDrops());
    }

    private static RegistryObject<Block> deepslateOre(String name) {
        return register(name, Block::new, () -> BlockBehaviour.Properties.of()
                .mapColor(MapColor.DEEPSLATE)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .sound(BlockSoundSets.DEEPSLATE)
                .strength(4.5F, 3.0F)
                .requiresCorrectToolForDrops());
    }

    private static RegistryObject<Block> rawBlock(String name) {
        return register(name, Block::new, () -> BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .sound(BlockSoundSets.STONE)
                .strength(5.0F, 6.0F)
                .requiresCorrectToolForDrops());
    }

    private static RegistryObject<Block> storage(String name) {
        return register(name, Block::new, () -> BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .sound(BlockSoundSets.METAL)
                .strength(5.0F, 10.0F)
                .requiresCorrectToolForDrops());
    }

    private static void storageSlab(String metal) {
        STORAGE_SLAB.put(metal, register(metal + "_block_slab", SlabBlock::new, () -> BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .sound("steel".equals(metal) ? BlockSoundSets.NETHERITE_BLOCK : BlockSoundSets.METAL)
                .strength(5.0F, 10.0F)
                .requiresCorrectToolForDrops()));
    }

    private static void sheetmetal(String name) {
        Supplier<BlockBehaviour.Properties> props = () -> BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .sound(BlockSoundSets.METAL)
                .strength(2.0F, 2.0F);
        SHEETMETAL.put(name, register(name, Block::new, props));
        SHEETMETAL_SLAB.put(name, register(name + "_slab", SlabBlock::new, props));
    }

    private static BlockBehaviour.Properties wood() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .ignitedByLava()
                .instrument(NoteBlockInstrument.BASS)
                .sound(BlockSoundSets.WOOD)
                .strength(2.0F, 5.0F);
    }

    /** {@code STANDARD_WOOD_PROPERTIES_NO_OVERLAY}: não tampa a vista. */
    private static BlockBehaviour.Properties woodNoOverlay() {
        return wood().isViewBlocking((state, level, pos, box) -> false);
    }

    private static BlockBehaviour.Properties woodNoOcclusion() {
        return wood().isViewBlocking((state, level, pos, box) -> false).noOcclusion().forceSolidOn();
    }

    private static BlockBehaviour.Properties stone(ResourceKey<BlockSoundSet> sound, MapColor color) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .sound(sound)
                .requiresCorrectToolForDrops();
    }

    private static RegistryObject<Block> brick(String name, MapColor color, float hardness, float resistance, ResourceKey<BlockSoundSet> sound) {
        return register(name, Block::new, () -> stone(sound, color).strength(hardness, resistance));
    }

    private static <B extends Block> RegistryObject<B> register(String name, Function<BlockBehaviour.Properties, B> factory,
                                                              Supplier<BlockBehaviour.Properties> props) {
        RegistryObject<B> entry = BLOCKS.register(name, () -> factory.apply(props.get().setId(BLOCKS.key(name))));
        if (!NO_ITEM.contains(name)) ORDER.add(entry);
        return entry;
    }
}
