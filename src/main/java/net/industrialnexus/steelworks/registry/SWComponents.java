package net.industrialnexus.steelworks.registry;

import net.industrialnexus.steelworks.wire.WireLink;
import com.mojang.serialization.Codec;
import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;

/** Componentes de dados dos itens do Steelworks ({@code IEApiDataComponents}). */
public final class SWComponents {
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Steelworks.MODID);

    /** A categoria das receitas de uma planta do engenheiro ({@code BLUEPRINT_TYPE}), como {@code components}. */
    public static final RegistryObject<DataComponentType<String>> BLUEPRINT = COMPONENTS.register("blueprint",
            () -> DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

    /** A primeira ponta de um fio sendo esticado ({@code WIRE_LINK}). */
    public static final RegistryObject<DataComponentType<WireLink>> WIRE_LINK = COMPONENTS.register("wire_link",
            () -> DataComponentType.<WireLink>builder().persistent(WireLink.CODEC).networkSynchronized(WireLink.STREAM_CODEC).build());

    /** As velas de um moinho quebrado ({@code WINDMILL_BLADES}). */
    public static final RegistryObject<DataComponentType<Integer>> WINDMILL_SAILS = COMPONENTS.register("windmill_sails",
            () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /** As pistas das ferramentas de prospecção, por veio ({@code SURVEY_HINTS}). */
    public static final RegistryObject<DataComponentType<java.util.List<net.industrialnexus.steelworks.item.SurveyToolsItem.VeinEntry>>> SURVEY_DATA =
            COMPONENTS.register("survey_data", () -> DataComponentType.<java.util.List<net.industrialnexus.steelworks.item.SurveyToolsItem.VeinEntry>>builder()
                    .persistent(net.industrialnexus.steelworks.item.SurveyToolsItem.VeinEntry.CODEC.listOf())
                    .networkSynchronized(net.industrialnexus.steelworks.item.SurveyToolsItem.VeinEntry.STREAM_CODEC.apply(ByteBufCodecs.list())).build());

    /** O que a sonda viu ({@code CORESAMPLE}). */
    public static final RegistryObject<DataComponentType<net.industrialnexus.steelworks.item.CoresampleItem.Data>> CORESAMPLE = COMPONENTS.register("coresample",
            () -> DataComponentType.<net.industrialnexus.steelworks.item.CoresampleItem.Data>builder()
                    .persistent(net.industrialnexus.steelworks.item.CoresampleItem.Data.CODEC)
                    .networkSynchronized(net.industrialnexus.steelworks.item.CoresampleItem.Data.STREAM_CODEC).build());

    /** Num mapa, os veios de cada marca de testemunho ({@code CORESAMPLE_MAP_DATA}). */
    public static final RegistryObject<DataComponentType<java.util.Map<String, java.util.List<net.minecraft.resources.Identifier>>>> CORESAMPLE_MAP_DATA =
            COMPONENTS.register("coresample_map_data", () -> DataComponentType.<java.util.Map<String, java.util.List<net.minecraft.resources.Identifier>>>builder()
                    .persistent(Codec.unboundedMap(Codec.STRING, net.minecraft.resources.Identifier.CODEC.listOf()))
                    .networkSynchronized(ByteBufCodecs.<io.netty.buffer.ByteBuf, String, java.util.List<net.minecraft.resources.Identifier>, java.util.Map<String, java.util.List<net.minecraft.resources.Identifier>>>map(
                            java.util.HashMap::new, ByteBufCodecs.STRING_UTF8, net.minecraft.resources.Identifier.STREAM_CODEC.apply(ByteBufCodecs.list()))).build());

    private SWComponents() {}
}
