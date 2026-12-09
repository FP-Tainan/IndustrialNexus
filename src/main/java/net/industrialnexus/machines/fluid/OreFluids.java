package net.industrialnexus.machines.fluid;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.machines.registry.IMComponents;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Linha de minério ({@code IFOreFluid}): minério + carne líquida → carne de minério crua → fermentada → pó. O material
 * vai no componente do fluido, então fluidos de minérios diferentes não se misturam. O material sai da tag
 * {@code c:ores/<material>}, e o produto é o primeiro item de {@code c:dusts/<material>} ou, se nenhum mod tiver pó
 * desse material, de {@code c:raw_materials/<material>}.
 */
public final class OreFluids {
    public static final int MEAT_PER_ORE = 200;
    public static final int RAW_PER_ORE = 150;
    public static final int FERMENTED_PER_PRODUCT = 100;
    public static final int PINK_SLIME_PER_INGOT = 2_000;
    private static final String ORES = "ores/";

    private OreFluids() {}

    public static FluidVariant raw(String material) {
        return withMaterial(IMFluids.Kind.RAW_ORE, material);
    }

    public static FluidVariant fermented(String material) {
        return withMaterial(IMFluids.Kind.FERMENTED_ORE, material);
    }

    private static FluidVariant withMaterial(IMFluids.Kind kind, String material) {
        return FluidVariant.of(IMFluids.fluid(kind), DataComponentPatch.builder().set(IMComponents.ORE_MATERIAL.get(), material).build());
    }

    /** Material do fluido de minério, ou null. */
    public static @Nullable String material(FluidVariant variant) {
        return variant.isBlank() ? null : variant.getComponents().get(IMComponents.ORE_MATERIAL.get());
    }

    /** Material do minério pela tag {@code c:ores/<material>}, ou null se não for minério. */
    public static @Nullable String materialOf(ItemStack stack) {
        if (stack.isEmpty()) return null;
        return BuiltInRegistries.ITEM.wrapAsHolder(stack.getItem()).tags()
                .map(TagKey::location)
                .filter(id -> id.getNamespace().equals("c") && id.getPath().startsWith(ORES) && id.getPath().length() > ORES.length())
                .map(id -> id.getPath().substring(ORES.length()))
                .findFirst().orElse(null);
    }

    /** O que a peneira devolve para o material: pó, ou material bruto se não houver pó. */
    public static ItemStack productOf(@Nullable String material) {
        if (material == null) return ItemStack.EMPTY;
        for (String group : new String[] {"dusts/", "raw_materials/"}) {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", group + material));
            for (Holder<Item> item : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) return new ItemStack(item);
        }
        return ItemStack.EMPTY;
    }
}
