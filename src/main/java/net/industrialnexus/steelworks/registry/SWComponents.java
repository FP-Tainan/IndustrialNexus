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

    private SWComponents() {}
}
