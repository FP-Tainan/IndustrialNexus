package net.industrialnexus.machines.registry;

import com.mojang.serialization.Codec;
import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.machines.IndustrialMachines;
import net.industrialnexus.machines.machine.storage.BlackHoleContents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;

/** Componentes de dados do Industrial Machines. */
public final class IMComponents {
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, IndustrialMachines.MODID);

    /** Material do fluido de minério, como {@code iron} (vem da tag {@code c:ores/iron}). */
    public static final RegistryObject<DataComponentType<String>> ORE_MATERIAL = COMPONENTS.register("ore_material",
            () -> new DataComponentType.Builder<String>().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

    /** Energia guardada no addon de campo de energia, em CW·tick. */
    public static final RegistryObject<DataComponentType<Long>> STORED_ENERGY = COMPONENTS.register("machine_energy",
            () -> new DataComponentType.Builder<Long>().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());

    /** Provedor de campo de energia ligado ao addon. */
    public static final RegistryObject<DataComponentType<BlockPos>> LINKED_POS = COMPONENTS.register("linked_pos",
            () -> new DataComponentType.Builder<BlockPos>().persistent(BlockPos.CODEC).networkSynchronized(BlockPos.STREAM_CODEC).build());

    /** Itens guardados na unidade de buraco negro. */
    public static final RegistryObject<DataComponentType<BlackHoleContents.StoredItems>> BLACK_HOLE_UNIT = COMPONENTS.register("black_hole_unit",
            () -> new DataComponentType.Builder<BlackHoleContents.StoredItems>().persistent(BlackHoleContents.StoredItems.CODEC)
                    .networkSynchronized(BlackHoleContents.StoredItems.STREAM_CODEC).build());

    /** Fluido guardado no tanque de buraco negro. */
    public static final RegistryObject<DataComponentType<BlackHoleContents.StoredFluid>> BLACK_HOLE_TANK = COMPONENTS.register("black_hole_tank",
            () -> new DataComponentType.Builder<BlackHoleContents.StoredFluid>().persistent(BlackHoleContents.StoredFluid.CODEC)
                    .networkSynchronized(BlackHoleContents.StoredFluid.STREAM_CODEC).build());

    /** Fluido guardado dentro de um item (alimentador de carne, broca infinita). */
    public static final RegistryObject<DataComponentType<BlackHoleContents.StoredFluid>> ITEM_FLUID = COMPONENTS.register("item_fluid",
            () -> new DataComponentType.Builder<BlackHoleContents.StoredFluid>().persistent(BlackHoleContents.StoredFluid.CODEC)
                    .networkSynchronized(BlackHoleContents.StoredFluid.STREAM_CODEC).build());

    /** Lado escolhido no addon de transferência. */
    public static final RegistryObject<DataComponentType<Direction>> TRANSFER_SIDE = COMPONENTS.register("transfer_side",
            () -> new DataComponentType.Builder<Direction>().persistent(Direction.CODEC).networkSynchronized(Direction.STREAM_CODEC).build());

    /** Nível escolhido na broca infinita (a área que ela quebra). */
    public static final RegistryObject<DataComponentType<Integer>> DRILL_TIER = COMPONENTS.register("drill_tier",
            () -> new DataComponentType.Builder<Integer>().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    private IMComponents() {}
}
