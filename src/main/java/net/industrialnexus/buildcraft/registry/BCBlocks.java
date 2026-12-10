package net.industrialnexus.buildcraft.registry;

import net.industrialnexus.buildcraft.BuildCraftReborn;
import net.industrialnexus.buildcraft.core.block.SpringBlock;
import net.industrialnexus.buildcraft.core.marker.MarkerBlock;
import net.industrialnexus.buildcraft.energy.engine.EngineBlock;
import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** Blocos do BuildCraft Reborn. */
public final class BCBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, BuildCraftReborn.MODID);

    // ── core: marcadores ──────────────────────────────────────────────────
    public static final RegistryObject<MarkerBlock> MARKER_VOLUME = BLOCKS.register("marker_volume",
            () -> new MarkerBlock(marker("marker_volume"), MarkerBlock.Kind.VOLUME));
    public static final RegistryObject<MarkerBlock> MARKER_PATH = BLOCKS.register("marker_path",
            () -> new MarkerBlock(marker("marker_path"), MarkerBlock.Kind.PATH));

    // ── core: fonte e decoração ───────────────────────────────────────────
    public static final RegistryObject<SpringBlock> WATER_SPRING = BLOCKS.register("water_spring",
            () -> new SpringBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BEDROCK).setId(BLOCKS.key("water_spring")),
                    () -> net.minecraft.world.level.material.Fluids.WATER));
    /** Fonte de petróleo: fica embaixo dos poços grandes e repõe o petróleo que a bomba tira. */
    public static final RegistryObject<SpringBlock> OIL_SPRING = BLOCKS.register("oil_spring",
            () -> new SpringBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BEDROCK).setId(BLOCKS.key("oil_spring")),
                    () -> net.industrialnexus.buildcraft.energy.fluid.BCFluids.get(net.industrialnexus.buildcraft.energy.fluid.BCFluids.Kind.OIL).fluid()));
    public static final RegistryObject<Block> DECORATED_DESTROY = decorated("decorated_destroy");
    public static final RegistryObject<Block> DECORATED_BLUEPRINT = decorated("decorated_blueprint");
    public static final RegistryObject<Block> DECORATED_TEMPLATE = decorated("decorated_template");
    public static final RegistryObject<Block> DECORATED_PAPER = decorated("decorated_paper");
    public static final RegistryObject<Block> DECORATED_LEATHER = decorated("decorated_leather");
    public static final RegistryObject<Block> DECORATED_LASER_BACK = decorated("decorated_laser_back");

    // ── energia: motores ──────────────────────────────────────────────────
    public static final RegistryObject<EngineBlock> REDSTONE_ENGINE = BLOCKS.register("redstone_engine",
            () -> new EngineBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("redstone_engine"))
                    .strength(2.0F, 3.0F).sound(net.minecraft.world.level.block.sounds.BlockSoundSets.WOOD), EngineBlock.Kind.REDSTONE));
    public static final RegistryObject<EngineBlock> STIRLING_ENGINE = BLOCKS.register("stirling_engine",
            () -> new EngineBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("stirling_engine"))
                    .strength(3.0F, 6.0F).sound(net.minecraft.world.level.block.sounds.BlockSoundSets.STONE).requiresCorrectToolForDrops(), EngineBlock.Kind.STIRLING));
    public static final RegistryObject<EngineBlock> CREATIVE_ENGINE = BLOCKS.register("creative_engine",
            () -> new EngineBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("creative_engine"))
                    .strength(3.0F, 6.0F).sound(net.minecraft.world.level.block.sounds.BlockSoundSets.METAL), EngineBlock.Kind.CREATIVE));
    public static final RegistryObject<EngineBlock> COMBUSTION_ENGINE = BLOCKS.register("combustion_engine",
            () -> new EngineBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("combustion_engine"))
                    .strength(3.0F, 6.0F).sound(net.minecraft.world.level.block.sounds.BlockSoundSets.METAL).requiresCorrectToolForDrops(), EngineBlock.Kind.COMBUSTION));

    // ── factory ───────────────────────────────────────────────────────────
    public static final RegistryObject<net.industrialnexus.buildcraft.factory.block.TankBlock> TANK = BLOCKS.register("tank",
            () -> new net.industrialnexus.buildcraft.factory.block.TankBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("tank"))
                    .strength(1.0F).sound(net.minecraft.world.level.block.sounds.BlockSoundSets.GLASS)));
    public static final RegistryObject<net.industrialnexus.buildcraft.factory.block.FactoryMachineBlock> PUMP = BLOCKS.register("pump",
            () -> new net.industrialnexus.buildcraft.factory.block.FactoryMachineBlock(machine("pump"), net.industrialnexus.buildcraft.factory.block.FactoryMachineBlock.Kind.PUMP));
    public static final RegistryObject<net.industrialnexus.buildcraft.factory.block.MiningWellBlock> MINING_WELL = BLOCKS.register("mining_well",
            () -> new net.industrialnexus.buildcraft.factory.block.MiningWellBlock(machine("mining_well")));
    public static final RegistryObject<net.industrialnexus.buildcraft.factory.block.FactoryMachineBlock> FLOOD_GATE = BLOCKS.register("flood_gate",
            () -> new net.industrialnexus.buildcraft.factory.block.FactoryMachineBlock(machine("flood_gate"), net.industrialnexus.buildcraft.factory.block.FactoryMachineBlock.Kind.FLOOD_GATE));
    public static final RegistryObject<net.industrialnexus.buildcraft.factory.block.FactoryMachineBlock> AUTO_WORKBENCH = BLOCKS.register("auto_workbench",
            () -> new net.industrialnexus.buildcraft.factory.block.FactoryMachineBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("auto_workbench"))
                    .strength(2.5F).sound(net.minecraft.world.level.block.sounds.BlockSoundSets.WOOD), net.industrialnexus.buildcraft.factory.block.FactoryMachineBlock.Kind.AUTO_WORKBENCH));
    public static final RegistryObject<net.industrialnexus.buildcraft.factory.block.MiningPipeBlock> MINING_PIPE = BLOCKS.register("mining_well_pipe",
            () -> new net.industrialnexus.buildcraft.factory.block.MiningPipeBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("mining_well_pipe"))
                    .strength(1.0F, 6.0F).sound(net.minecraft.world.level.block.sounds.BlockSoundSets.METAL).noLootTable()));
    public static final RegistryObject<net.industrialnexus.buildcraft.factory.block.DistillerBlock> DISTILLER = BLOCKS.register("distiller",
            () -> new net.industrialnexus.buildcraft.factory.block.DistillerBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("distiller"))
                    .strength(2.0F, 6.0F).sound(net.minecraft.world.level.block.sounds.BlockSoundSets.METAL)));
    public static final RegistryObject<net.industrialnexus.buildcraft.factory.block.HeatExchangerBlock> HEAT_EXCHANGER = BLOCKS.register("heat_exchanger",
            () -> new net.industrialnexus.buildcraft.factory.block.HeatExchangerBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("heat_exchanger"))
                    .strength(2.0F, 6.0F).sound(net.minecraft.world.level.block.sounds.BlockSoundSets.METAL)));
    public static final RegistryObject<net.industrialnexus.buildcraft.factory.block.WaterGelBlock> WATER_GEL = BLOCKS.register("water_gel",
            () -> new net.industrialnexus.buildcraft.factory.block.WaterGelBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("water_gel"))
                    .strength(0.4F).sound(net.minecraft.world.level.block.sounds.BlockSoundSets.SLIME_BLOCK)));

    // ── builders ──────────────────────────────────────────────────────────
    public static final RegistryObject<net.industrialnexus.buildcraft.builders.block.QuarryBlock> QUARRY = BLOCKS.register("quarry",
            () -> new net.industrialnexus.buildcraft.builders.block.QuarryBlock(machine("quarry")));
    public static final RegistryObject<net.industrialnexus.buildcraft.builders.block.FillerBlock> FILLER = BLOCKS.register("filler",
            () -> new net.industrialnexus.buildcraft.builders.block.FillerBlock(machine("filler")));
    public static final RegistryObject<net.industrialnexus.buildcraft.builders.block.FrameBlock> FRAME = BLOCKS.register("frame",
            () -> new net.industrialnexus.buildcraft.builders.block.FrameBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("frame"))
                    .strength(0.5F, 6.0F).sound(net.minecraft.world.level.block.sounds.BlockSoundSets.METAL).noLootTable()));

    // ── silicon ───────────────────────────────────────────────────────────
    public static final RegistryObject<net.industrialnexus.buildcraft.silicon.block.LaserBlock> LASER = BLOCKS.register("laser",
            () -> new net.industrialnexus.buildcraft.silicon.block.LaserBlock(machine("laser")));
    public static final RegistryObject<net.industrialnexus.buildcraft.silicon.block.LaserTableBlock> ASSEMBLY_TABLE = BLOCKS.register("assembly_table",
            () -> new net.industrialnexus.buildcraft.silicon.block.LaserTableBlock(machine("assembly_table"),
                    net.industrialnexus.buildcraft.silicon.block.LaserTableBlock.Kind.ASSEMBLY));
    public static final RegistryObject<net.industrialnexus.buildcraft.silicon.block.LaserTableBlock> ADVANCED_CRAFTING_TABLE = BLOCKS.register("advanced_crafting_table",
            () -> new net.industrialnexus.buildcraft.silicon.block.LaserTableBlock(machine("advanced_crafting_table"),
                    net.industrialnexus.buildcraft.silicon.block.LaserTableBlock.Kind.ADVANCED_CRAFTING));

    // ── builders: arquiteto e construtor ──────────────────────────────────
    public static final RegistryObject<net.industrialnexus.buildcraft.builders.block.ArchitectTableBlock> ARCHITECT_TABLE = BLOCKS.register("architect_table",
            () -> new net.industrialnexus.buildcraft.builders.block.ArchitectTableBlock(machine("architect_table")));
    public static final RegistryObject<net.industrialnexus.buildcraft.builders.block.BuilderBlock> BUILDER = BLOCKS.register("builder",
            () -> new net.industrialnexus.buildcraft.builders.block.BuilderBlock(machine("builder")));
    public static final RegistryObject<net.industrialnexus.buildcraft.builders.block.LibraryBlock> LIBRARY = BLOCKS.register("library",
            () -> new net.industrialnexus.buildcraft.builders.block.LibraryBlock(machine("library")));
    public static final RegistryObject<net.industrialnexus.buildcraft.builders.block.ReplacerBlock> REPLACER = BLOCKS.register("replacer",
            () -> new net.industrialnexus.buildcraft.builders.block.ReplacerBlock(machine("replacer")));

    public static final RegistryObject<net.industrialnexus.buildcraft.transport.block.FilteredBufferBlock> FILTERED_BUFFER = BLOCKS.register("filtered_buffer",
            () -> new net.industrialnexus.buildcraft.transport.block.FilteredBufferBlock(machine("filtered_buffer")));

    // ── transport: tubos ──────────────────────────────────────────────────
    public static final java.util.Map<net.industrialnexus.buildcraft.transport.PipeType, RegistryObject<net.industrialnexus.buildcraft.transport.block.PipeBlock>> PIPES =
            new java.util.EnumMap<>(net.industrialnexus.buildcraft.transport.PipeType.class);

    static {
        for (net.industrialnexus.buildcraft.transport.PipeType type : net.industrialnexus.buildcraft.transport.PipeType.values()) {
            String name = type.blockId();
            PIPES.put(type, BLOCKS.register(name, () -> type == net.industrialnexus.buildcraft.transport.PipeType.LAPIS
                    ? new net.industrialnexus.buildcraft.transport.block.ColoredPipeBlock(pipe(name), type, net.industrialnexus.buildcraft.transport.PipeFlow.ITEM)
                    : type == net.industrialnexus.buildcraft.transport.PipeType.DAIZULI
                    ? new net.industrialnexus.buildcraft.transport.block.DaizuliPipeBlock(pipe(name), type, net.industrialnexus.buildcraft.transport.PipeFlow.ITEM)
                    : type.directional()
                    ? new net.industrialnexus.buildcraft.transport.block.DirectionalPipeBlock(pipe(name), type, net.industrialnexus.buildcraft.transport.PipeFlow.ITEM)
                    : new net.industrialnexus.buildcraft.transport.block.PipeBlock(pipe(name), type, net.industrialnexus.buildcraft.transport.PipeFlow.ITEM)));
        }
    }

    /** Tubos de fluidos (sem obsidiana e estrutura). */
    public static final java.util.Map<net.industrialnexus.buildcraft.transport.PipeType, RegistryObject<net.industrialnexus.buildcraft.transport.block.PipeBlock>> FLUID_PIPES =
            new java.util.EnumMap<>(net.industrialnexus.buildcraft.transport.PipeType.class);

    static {
        for (net.industrialnexus.buildcraft.transport.PipeType type : net.industrialnexus.buildcraft.transport.PipeType.values()) {
            if (!type.hasFluidPipe()) continue;
            String name = type.fluidBlockId();
            FLUID_PIPES.put(type, BLOCKS.register(name, () -> type.directional()
                    ? new net.industrialnexus.buildcraft.transport.block.DirectionalPipeBlock(pipe(name), type, net.industrialnexus.buildcraft.transport.PipeFlow.FLUID)
                    : new net.industrialnexus.buildcraft.transport.block.PipeBlock(pipe(name), type, net.industrialnexus.buildcraft.transport.PipeFlow.FLUID)));
        }
    }

    private BCBlocks() {}

    private static BlockBehaviour.Properties pipe(String name) {
        return BlockBehaviour.Properties.of().setId(BLOCKS.key(name)).strength(0.25F).sound(net.minecraft.world.level.block.sounds.BlockSoundSets.GLASS);
    }

    private static BlockBehaviour.Properties machine(String name) {
        return BlockBehaviour.Properties.of().setId(BLOCKS.key(name)).strength(3.0F, 6.0F).sound(net.minecraft.world.level.block.sounds.BlockSoundSets.METAL).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties marker(String name) {
        return BlockBehaviour.Properties.of().setId(BLOCKS.key(name)).noCollision().instabreak().sound(net.minecraft.world.level.block.sounds.BlockSoundSets.WOOD)
                .lightLevel(state -> 7).pushReaction(PushReaction.POPPED);
    }

    private static RegistryObject<Block> decorated(String name) {
        return BLOCKS.register(name, () -> new Block(BlockBehaviour.Properties.of().setId(BLOCKS.key(name))
                .strength(1.5F, 6.0F).sound(net.minecraft.world.level.block.sounds.BlockSoundSets.STONE)));
    }
}
