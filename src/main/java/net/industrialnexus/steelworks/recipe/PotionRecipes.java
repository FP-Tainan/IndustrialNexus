package net.industrialnexus.steelworks.recipe;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.fluid.PotionFluid;
import net.industrialnexus.steelworks.fluid.PotionFluid.BottleType;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.BrewingRecipe;
import net.minecraft.world.item.crafting.PotionIngredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * As receitas de poção do misturador e da envasadora ({@code PotionRecipeGenerators}: {@code mixer_potion_list} e
 * {@code potion_bottling_list}). O IE lia as conversões do suporte de poções; na 26.4 elas são receitas
 * ({@code minecraft:brewing}), então a conta sai das que levam uma poção comum a outra poção comum. Refeita ao abrir o
 * servidor e a cada recarga, como a reciclagem.
 */
public final class PotionRecipes {
    /** {@code registerPotionRecipe}: toda receita de poção do misturador gasta 6.400 Flux. */
    public static final int ENERGY = 6400;
    private static final TagKey<Item> GUNPOWDERS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "gunpowders"));

    private static volatile List<SWRecipes.Mixer> mixer = List.of();
    private static volatile List<SWRecipes.Bottling> bottling = List.of();

    private PotionRecipes() {}

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(PotionRecipes::refresh);
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, manager, success) -> {
            if (success) refresh(server);
        });
    }

    public static List<SWRecipes.Mixer> mixer() {
        return mixer;
    }

    public static List<SWRecipes.Bottling> bottling() {
        return bottling;
    }

    /** Uma conversão do suporte de poções: de uma poção a outra, com o reagente. */
    private record Conversion(Identifier id, Holder<Potion> from, Holder<Potion> to, PotionIngredient reagent) {
    }

    /**
     * {@code applyToAllPotionRecipes}: as receitas do suporte que levam a poção comum a outra poção comum, menos as que
     * dão poção mundana ou espessa. Uma receita que aceita várias poções de entrada vira uma conversão por poção.
     */
    private static List<Conversion> conversions(MinecraftServer server) {
        List<RecipeHolder<?>> holders = new ArrayList<>(server.getRecipeManager().getRecipes());
        holders.sort(Comparator.comparing(holder -> holder.id().identifier().toString()));
        List<Conversion> list = new ArrayList<>();
        for (RecipeHolder<?> holder : holders) {
            if (holder.value().getType() != RecipeType.BREWING || !(holder.value() instanceof BrewingRecipe recipe)) continue;
            ItemStack output = recipe.getOutput().create();
            if (!output.is(Items.POTION)) continue;
            Holder<Potion> to = potion(output);
            if (to.is(Potions.MUNDANE) || to.is(Potions.THICK)) continue;
            PotionIngredient input = recipe.getInput();
            if (!input.ingredient().test(new ItemStack(Items.POTION))) continue;
            var potions = input.potions().flatMap(p -> p.potions());
            if (potions.isEmpty()) continue;
            for (Holder<Potion> from : potions.get()) list.add(new Conversion(holder.id().identifier(), from, to, recipe.getReagent()));
        }
        return list;
    }

    /** {@code PotionContents.createItemStack}, como molde. */
    private static net.minecraft.world.item.ItemStackTemplate template(Item item, Holder<Potion> potion) {
        return new net.minecraft.world.item.ItemStackTemplate(item, net.minecraft.core.component.DataComponentPatch.builder()
                .set(DataComponents.POTION_CONTENTS, new PotionContents(potion)).build());
    }

    private static Holder<Potion> potion(ItemStack stack) {
        return stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).potion().orElse(Potions.WATER);
    }

    private static String path(Holder<Potion> potion) {
        Identifier id = potion.unwrapKey().map(ResourceKey::identifier).orElseThrow();
        return id.getNamespace() + "/" + id.getPath();
    }

    private static String name(BottleType bottle) {
        return bottle.getSerializedName();
    }

    public static void refresh(MinecraftServer server) {
        List<Conversion> conversions = conversions(server);
        List<SWRecipes.Mixer> mixes = new ArrayList<>();
        // poções que saem de alguma conversão, na ordem da primeira; cada uma ganha uma vez as passagens de frasco
        Set<Holder<Potion>> outputs = new LinkedHashSet<>();
        for (Conversion conversion : conversions) {
            Identifier source = conversion.id();
            for (BottleType bottle : BottleType.values()) {
                mixes.add(new SWRecipes.Mixer(
                        Steelworks.id("mixer/potion/" + source.getNamespace() + "/" + source.getPath() + "/" + path(conversion.from()) + "/" + name(bottle)),
                        PotionFluid.ingredient(conversion.from(), bottle), 1000,
                        List.of(new SWRecipes.SizedInput(conversion.reagent(), 1, "")),
                        PotionFluid.variant(java.util.Optional.of(conversion.to()), bottle), 1000, ENERGY));
            }
            outputs.add(conversion.to());
        }
        for (Holder<Potion> potion : outputs) {
            // a comum com pólvora vira de arremesso; a de arremesso com bafo do dragão, persistente
            mixes.add(new SWRecipes.Mixer(Steelworks.id("mixer/potion/splash/" + path(potion)),
                    PotionFluid.ingredient(potion, BottleType.REGULAR), 1000,
                    List.of(new SWRecipes.SizedInput(stack -> stack.is(GUNPOWDERS), 1, "#c:gunpowders")),
                    PotionFluid.variant(java.util.Optional.of(potion), BottleType.SPLASH), 1000, ENERGY));
            mixes.add(new SWRecipes.Mixer(Steelworks.id("mixer/potion/lingering/" + path(potion)),
                    PotionFluid.ingredient(potion, BottleType.SPLASH), 1000,
                    List.of(new SWRecipes.SizedInput(stack -> stack.is(Items.DRAGON_BREATH), 1, "minecraft:dragon_breath")),
                    PotionFluid.variant(java.util.Optional.of(potion), BottleType.LINGERING), 1000, ENERGY));
        }
        // envasadora: os três frascos de cada poção que sai (e da água) e o cartucho de frasco das poções que saem
        Map<Holder<Potion>, Boolean> bottled = new LinkedHashMap<>();
        for (Holder<Potion> potion : outputs) bottled.put(potion, true);
        bottled.put(Potions.WATER, false);
        List<SWRecipes.Bottling> fills = new ArrayList<>();
        for (Map.Entry<Holder<Potion>, Boolean> entry : bottled.entrySet()) {
            Holder<Potion> potion = entry.getKey();
            for (BottleType bottle : BottleType.values()) {
                fills.add(new SWRecipes.Bottling(Steelworks.id("bottling/potion/" + name(bottle) + "/" + path(potion)),
                        PotionFluid.ingredient(potion, bottle), 250,
                        List.of(new SWRecipes.SizedInput(stack -> stack.is(Items.GLASS_BOTTLE), 1, "minecraft:glass_bottle")),
                        List.of(template(bottle.bottleItem(), potion))));
            }
        }
        Item bullet = SWItems.BULLET_POTION.get();
        for (Holder<Potion> potion : outputs) {
            fills.add(new SWRecipes.Bottling(Steelworks.id("bottling/potion/bullet/" + path(potion)),
                    PotionFluid.ingredient(potion, BottleType.REGULAR), 250,
                    List.of(new SWRecipes.SizedInput(stack -> stack.is(bullet), 1, "industrialnexus:bullet_potion")),
                    List.of(template(bullet, potion))));
        }
        mixer = List.copyOf(mixes);
        bottling = List.copyOf(fills);
        Steelworks.LOGGER.info("Receitas de poção: {} do misturador e {} da envasadora, de {} poções", mixes.size(), fills.size(), bottled.size());
    }
}
