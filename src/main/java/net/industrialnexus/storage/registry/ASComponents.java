package net.industrialnexus.storage.registry;

import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.storage.AdvancedStorage;
import net.industrialnexus.storage.craft.CraftPattern;
import net.industrialnexus.storage.disk.DiskContents;
import net.industrialnexus.storage.disk.FluidContents;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;

/** Componentes de dados do Armazenamento Avançado. */
public final class ASComponents {
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, AdvancedStorage.MODID);

    /** Itens guardados num disco de armazenamento. */
    public static final RegistryObject<DataComponentType<DiskContents>> DISK_CONTENTS = COMPONENTS.register("disk_contents",
            () -> new DataComponentType.Builder<DiskContents>().persistent(DiskContents.CODEC)
                    .networkSynchronized(DiskContents.STREAM_CODEC).build());

    /** O ponto de acesso a que um terminal sem fio está vinculado. */
    public static final RegistryObject<DataComponentType<GlobalPos>> LINKED_POINT = COMPONENTS.register("linked_point",
            () -> new DataComponentType.Builder<GlobalPos>().persistent(GlobalPos.CODEC)
                    .networkSynchronized(GlobalPos.STREAM_CODEC).build());

    /** A receita gravada num padrão. */
    public static final RegistryObject<DataComponentType<CraftPattern>> PATTERN = COMPONENTS.register("crafting_pattern",
            () -> new DataComponentType.Builder<CraftPattern>().persistent(CraftPattern.CODEC)
                    .networkSynchronized(CraftPattern.STREAM_CODEC).build());

    /** Fluidos guardados num disco de fluidos. */
    public static final RegistryObject<DataComponentType<FluidContents>> FLUID_CONTENTS = COMPONENTS.register("fluid_contents",
            () -> new DataComponentType.Builder<FluidContents>().persistent(FluidContents.CODEC)
                    .networkSynchronized(FluidContents.STREAM_CODEC).build());

    /** A frequência de um par de cristais vinculados. */
    public static final RegistryObject<DataComponentType<Long>> BRIDGE_FREQUENCY = COMPONENTS.register("bridge_frequency",
            () -> new DataComponentType.Builder<Long>().persistent(com.mojang.serialization.Codec.LONG)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_LONG).build());

    /** O filtro copiado por um Cartão de Memória: a amostra e, em "amount", a casa dela mais um. */
    public static final RegistryObject<DataComponentType<DiskContents>> CARD_MEMORY = COMPONENTS.register("card_memory",
            () -> new DataComponentType.Builder<DiskContents>().persistent(DiskContents.CODEC)
                    .networkSynchronized(DiskContents.STREAM_CODEC).build());

    /** O número de um Disco Espacial: a chave dos blocos dele no que fica salvo com o mundo. */
    public static final RegistryObject<DataComponentType<Long>> SPATIAL_ID = COMPONENTS.register("spatial_id",
            () -> new DataComponentType.Builder<Long>().persistent(com.mojang.serialization.Codec.LONG)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_LONG).build());
    /** Quantos blocos o Disco Espacial guarda (só para a dica do item). */
    public static final RegistryObject<DataComponentType<Integer>> SPATIAL_BLOCKS = COMPONENTS.register("spatial_blocks",
            () -> new DataComponentType.Builder<Integer>().persistent(com.mojang.serialization.Codec.INT)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT).build());

    /** A cor escolhida no Aplicador de Cor: a posição dela em {@code CableColor} (zero limpa). */
    public static final RegistryObject<DataComponentType<Integer>> APPLICATOR_COLOR = COMPONENTS.register("applicator_color",
            () -> new DataComponentType.Builder<Integer>().persistent(com.mojang.serialization.Codec.INT)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT).build());

    private ASComponents() {}
}
