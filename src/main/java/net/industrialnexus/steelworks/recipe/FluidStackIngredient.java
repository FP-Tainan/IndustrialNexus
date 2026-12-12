package net.industrialnexus.steelworks.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.MiningDrillItem;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/**
 * O fluido como ingrediente da bancada ({@code IngredientFluidStack}): serve qualquer recipiente que tenha ao menos
 * {@code amount} mB do fluido, o balde ou o galão. O balde volta vazio pela receita do próprio balde, e o galão volta com
 * 1.000 mB a menos ({@code JerrycanItem.getCraftingRemainder}); as receitas de bancada do IE pedem sempre um balde.
 */
public record FluidStackIngredient(Fluid fluid, int amount) implements CustomIngredient {
    public static final Identifier ID = Steelworks.id("fluid_stack");
    public static final MapCodec<FluidStackIngredient> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter(FluidStackIngredient::fluid),
            Codec.INT.fieldOf("amount").forGetter(FluidStackIngredient::amount)
    ).apply(instance, FluidStackIngredient::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, FluidStackIngredient> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(net.minecraft.core.registries.Registries.FLUID), FluidStackIngredient::fluid,
            ByteBufCodecs.VAR_INT, FluidStackIngredient::amount,
            FluidStackIngredient::new);
    public static final CustomIngredientSerializer<FluidStackIngredient> SERIALIZER = new CustomIngredientSerializer<>() {
        @Override
        public Identifier getIdentifier() {
            return ID;
        }

        @Override
        public MapCodec<FluidStackIngredient> getCodec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FluidStackIngredient> getStreamCodec() {
            return STREAM_CODEC;
        }
    };

    public static void register() {
        CustomIngredientSerializer.register(SERIALIZER);
    }

    /** {@code test}: o fluido que o recipiente tem, se é este e se dá a quantia. */
    @Override
    public boolean test(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Storage<FluidVariant> storage = ContainerItemContext.withConstant(stack).find(FluidStorage.ITEM);
        if (storage == null) return false;
        for (StorageView<FluidVariant> view : storage.nonEmptyViews()) {
            if (view.getResource().getFluid() == this.fluid && view.getAmount() >= this.amount * MiningDrillItem.MB) return true;
        }
        return false;
    }

    /** {@code getItems}: o balde do fluido; e o galão, que leva qualquer fluido. */
    @Override
    public Stream<Holder<Item>> items() {
        Stream<Holder<Item>> jerrycan = Stream.of(BuiltInRegistries.ITEM.wrapAsHolder(SWItems.JERRYCAN.get()));
        net.minecraft.resources.ResourceKey<Item> bucket = this.fluid.getBucket();
        if (bucket == null) return jerrycan;
        Stream<Holder<Item>> bucketItem = BuiltInRegistries.ITEM.get(bucket).stream().map(holder -> (Holder<Item>) holder);
        return Stream.concat(bucketItem, jerrycan);
    }

    @Override
    public boolean requiresTesting() {
        return true;
    }

    @Override
    public CustomIngredientSerializer<?> getSerializer() {
        return SERIALIZER;
    }
}
