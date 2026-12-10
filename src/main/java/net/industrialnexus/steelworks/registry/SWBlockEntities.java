package net.industrialnexus.steelworks.registry;

import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.AlloyKilnBlockEntity;
import net.industrialnexus.steelworks.block.entity.CokeOvenBlockEntity;
import net.industrialnexus.steelworks.block.entity.CrudeBlastFurnaceBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.Set;

/** Block entities do Steelworks (só os mestres das estruturas). */
public final class SWBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Steelworks.MODID);

    public static final RegistryObject<BlockEntityType<CokeOvenBlockEntity>> COKE_OVEN = BLOCK_ENTITIES.register("coke_oven",
            () -> new BlockEntityType<>(CokeOvenBlockEntity::new, Set.of(SWBlocks.COKE_OVEN.get())));
    public static final RegistryObject<BlockEntityType<CrudeBlastFurnaceBlockEntity>> CRUDE_BLAST_FURNACE = BLOCK_ENTITIES.register("crude_blast_furnace",
            () -> new BlockEntityType<>(CrudeBlastFurnaceBlockEntity::new, Set.of(SWBlocks.CRUDE_BLAST_FURNACE.get())));
    public static final RegistryObject<BlockEntityType<AlloyKilnBlockEntity>> ALLOY_KILN = BLOCK_ENTITIES.register("alloy_kiln",
            () -> new BlockEntityType<>(AlloyKilnBlockEntity::new, Set.of(SWBlocks.ALLOY_KILN.get())));

    private SWBlockEntities() {}
}
