package net.industrialnexus.ic2.registry;
import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;

import net.minecraft.core.registries.Registries;
import net.industrialnexus.ic2.IC2Reborn;
import net.industrialnexus.ic2.block.entity.MachineBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.Set;

/** Block entities used by IC2 Reborn machines. */
public class IC2BlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, IC2Reborn.MODID);

    public static final RegistryObject<BlockEntityType<MachineBlockEntity>> MACHINE =
            BLOCK_ENTITY_TYPES.register("machine", () ->
                    new BlockEntityType<>(MachineBlockEntity::new, Set.of(autoBlocks())));

    public static final RegistryObject<BlockEntityType<net.industrialnexus.ic2.crop.CropBlockEntity>> CROP =
            BLOCK_ENTITY_TYPES.register("crop", () ->
                    new BlockEntityType<>(net.industrialnexus.ic2.crop.CropBlockEntity::new, Set.of(IC2Blocks.CROP.get())));
    public static final RegistryObject<BlockEntityType<net.industrialnexus.ic2.block.entity.TeleporterBlockEntity>> TELEPORTER =
            BLOCK_ENTITY_TYPES.register("teleporter", () ->
                    new BlockEntityType<>(net.industrialnexus.ic2.block.entity.TeleporterBlockEntity::new, Set.of(IC2AutoBlocks.TELEPORTER.get())));
    private static Block[] autoBlocks() {
        return IC2AutoBlocks.BLOCKS.getEntries().stream()
                .map(RegistryObject::get)
                .toArray(Block[]::new);
    }
}
