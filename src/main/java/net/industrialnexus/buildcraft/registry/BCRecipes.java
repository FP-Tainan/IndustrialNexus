package net.industrialnexus.buildcraft.registry;

import net.industrialnexus.buildcraft.BuildCraftReborn;
import net.industrialnexus.buildcraft.transport.plug.FacadeRecipe;
import net.industrialnexus.energy.registry.DeferredRegister;
import net.industrialnexus.energy.registry.RegistryObject;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;

/** Tipos de receita especiais do BuildCraft Reborn. */
public final class BCRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, BuildCraftReborn.MODID);

    /** Fachadas: 3 tubos de estrutura + bloco; fachada sozinha alterna vazada. */
    public static final RegistryObject<RecipeSerializer<FacadeRecipe>> FACADE = RECIPE_SERIALIZERS.register("facade",
            () -> new RecipeSerializer<>(FacadeRecipe.MAP_CODEC, FacadeRecipe.STREAM_CODEC));

    private BCRecipes() {}
}
