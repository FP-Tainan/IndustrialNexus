package net.industrialnexus.steelworks.registry;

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

    private SWComponents() {}
}
